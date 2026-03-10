package com.openalpha.controllers;

import com.openalpha.dto.AddHoldingRequest;
import com.openalpha.dto.CreatePortfolioRequest;
import com.openalpha.dto.PortfolioResponse;
import com.openalpha.models.User;
import com.openalpha.services.AuthService;
import com.openalpha.services.PortfolioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/portfolio")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
@Slf4j
public class PortfolioController {

    private final PortfolioService portfolioService;
    private final AuthService authService;

    /**
     * Creates a new portfolio for the authenticated user.
     *
     * @param request the portfolio creation details (name)
     * @return 201 Created with the new PortfolioResponse
     */
    @PostMapping("/create")
    public ResponseEntity<PortfolioResponse> createPortfolio(
            @Valid @RequestBody CreatePortfolioRequest request) {
        Long userId = getCurrentUserId();
        log.info("POST /portfolio/create - user={}, name={}", userId, request.name());
        PortfolioResponse response = portfolioService.createPortfolio(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Adds or updates a stock holding in the specified portfolio.
     *
     * @param portfolioId the target portfolio ID
     * @param request     holding details (ticker, shares, purchasePrice)
     * @return 200 OK with the updated PortfolioResponse
     */
    @PostMapping("/{portfolioId}/add-stock")
    public ResponseEntity<PortfolioResponse> addHolding(
            @PathVariable Long portfolioId,
            @Valid @RequestBody AddHoldingRequest request) {
        Long userId = getCurrentUserId();
        log.info("POST /portfolio/{}/add-stock - user={}, ticker={}", portfolioId, userId, request.ticker());
        PortfolioResponse response = portfolioService.addHolding(userId, portfolioId, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a specific portfolio with enriched current market data.
     *
     * @param portfolioId the portfolio ID to retrieve
     * @return 200 OK with the PortfolioResponse
     */
    @GetMapping("/{portfolioId}")
    public ResponseEntity<PortfolioResponse> getPortfolio(@PathVariable Long portfolioId) {
        Long userId = getCurrentUserId();
        log.info("GET /portfolio/{} - user={}", portfolioId, userId);
        PortfolioResponse response = portfolioService.getPortfolio(userId, portfolioId);
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all portfolios for the authenticated user.
     *
     * @return 200 OK with the list of PortfolioResponse objects
     */
    @GetMapping("/")
    public ResponseEntity<List<PortfolioResponse>> getAllPortfolios() {
        Long userId = getCurrentUserId();
        log.info("GET /portfolio/ - user={}", userId);
        List<PortfolioResponse> portfolios = portfolioService.getUserPortfolios(userId);
        return ResponseEntity.ok(portfolios);
    }

    // -------------------------------------------------------------------------
    // Helper
    // -------------------------------------------------------------------------

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();
        User user = authService.getCurrentUser(email);
        return user.getId();
    }
}
