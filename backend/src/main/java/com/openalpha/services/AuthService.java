package com.openalpha.services;

import org.springframework.beans.factory.annotation.Autowired;

import com.openalpha.dto.AuthResponse;
import com.openalpha.dto.LoginRequest;
import com.openalpha.dto.RegisterRequest;
import com.openalpha.exception.ResourceNotFoundException;
import com.openalpha.exception.UserAlreadyExistsException;
import com.openalpha.models.SubscriptionTier;
import com.openalpha.models.User;
import com.openalpha.repositories.UserRepository;
import com.openalpha.security.JwtTokenProvider;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;

    @Value("${app.jwt.expiration}")
    private long jwtExpiration;

    /**
     * Registers a new user account.
     * Validates email uniqueness, hashes the password, and persists the user.
     *
     * @param request the registration details
     * @return AuthResponse containing the JWT token and user metadata
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering new user with email: {}", request.email());

        if (userRepository.existsByEmail(request.email())) {
            throw new UserAlreadyExistsException(request.email());
        }

        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .subscriptionTier(SubscriptionTier.FREE)
                .build();

        User savedUser = userRepository.save(user);
        log.info("User registered successfully with id: {}", savedUser.getId());

        String token = jwtTokenProvider.generateToken(savedUser.getEmail());

        return new AuthResponse(
                token,
                "Bearer",
                savedUser.getEmail(),
                savedUser.getSubscriptionTier().name(),
                jwtExpiration
        );
    }

    /**
     * Authenticates a user and returns a JWT token.
     *
     * @param request the login credentials
     * @return AuthResponse containing the JWT token and user metadata
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for email: {}", request.email());

        // Delegate authentication to Spring Security (throws BadCredentialsException on failure)
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));

        String token = jwtTokenProvider.generateToken(email);
        log.info("User '{}' authenticated successfully", email);

        return new AuthResponse(
                token,
                "Bearer",
                user.getEmail(),
                user.getSubscriptionTier().name(),
                jwtExpiration
        );
    }

    /**
     * Retrieves the User entity for the given email address.
     *
     * @param email the authenticated user's email
     * @return the User entity
     */
    @Transactional(readOnly = true)
    public User getCurrentUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }
}
