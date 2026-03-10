package com.openalpha.config;

import com.openalpha.exception.SubscriptionLimitException;
import com.openalpha.models.SubscriptionTier;
import com.openalpha.models.User;
import com.openalpha.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class SubscriptionAspect {

    private final UserRepository userRepository;

    @Around("@annotation(requiresSubscription)")
    public Object enforceSubscription(ProceedingJoinPoint joinPoint,
                                      RequiresSubscription requiresSubscription) throws Throwable {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new SubscriptionLimitException("Authentication required to access this feature");
        }

        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new SubscriptionLimitException("User not found"));

        SubscriptionTier userTier = user.getSubscriptionTier();
        SubscriptionTier requiredTier = requiresSubscription.minimum();

        if (!hasRequiredTier(userTier, requiredTier)) {
            log.warn("User '{}' with tier '{}' attempted to access feature requiring '{}' tier",
                    email, userTier, requiredTier);
            throw new SubscriptionLimitException(requiredTier.name(), userTier.name());
        }

        log.debug("User '{}' with tier '{}' granted access to {}.{}",
                email, userTier,
                joinPoint.getTarget().getClass().getSimpleName(),
                joinPoint.getSignature().getName());

        return joinPoint.proceed();
    }

    /**
     * Determines if the user's subscription tier meets the minimum required tier.
     * Tier ordering: FREE (0) < PRO (1) < ENTERPRISE (2)
     * Uses ordinal comparison: higher ordinal = higher tier.
     */
    private boolean hasRequiredTier(SubscriptionTier userTier, SubscriptionTier requiredTier) {
        return userTier.ordinal() >= requiredTier.ordinal();
    }
}
