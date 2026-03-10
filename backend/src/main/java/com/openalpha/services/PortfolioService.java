package com.openalpha.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.openalpha.dto.AddHoldingRequest;
import com.openalpha.dto.CreatePortfolioRequest;
import com.openalpha.dto.HoldingDto;
import com.openalpha.dto.PortfolioResponse;
import com.openalpha.exception.ResourceNotFoundException;
import com.openalpha.exception.SubscriptionLimitException;
import com.openalpha.models.Portfolio;
import com.openalpha.models.PortfolioHolding;
import com.openalpha.models.SubscriptionTier;
import com.openalpha.models.User;
import com.openalpha.repositories.PortfolioHoldingRepository;
import com.openalpha.repositories.PortfolioRepository;
import com.openalpha.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PortfolioService {

    private static final int FREE_TIER_MAX_PORTFOLIOS = 1;

    private final PortfolioRepository portfolioRepository;
    private final PortfolioHoldingRepository holdingRepository;
    private final UserRepository userRepository;
    private final YahooFinanceClient yahooFinanceClient;

    /**
     * Creates a new portfolio for the user.
     * FREE tier users are limited to 1 portfolio.
     */
    @Transactional
    public PortfolioResponse createPortfolio(Long userId, CreatePortfolioRequest request) {
        User user = loadUser(userId);

        if (user.getSubscriptionTier() == SubscriptionTier.FREE) {
            long existingCount = portfolioRepository.countByUserId(userId);
            if (existingCount >= FREE_TIER_MAX_PORTFOLIOS) {
                throw new SubscriptionLimitException(
                        "FREE tier users can only have " + FREE_TIER_MAX_PORTFOLIOS + " portfolio. "
                                + "Upgrade to PRO or ENTERPRISE to create unlimited portfolios."
                );
            }
        }

        Portfolio portfolio = Portfolio.builder()
                .user(user)
                .name(request.name())
                .build();

        Portfolio saved = portfolioRepository.save(portfolio);
        log.info("Created portfolio '{}' (id={}) for user id={}", saved.getName(), saved.getId(), userId);

        return toPortfolioResponse(saved, List.of());
    }

    /**
     * Adds or updates a holding in the specified portfolio.
     * If the ticker already exists in the portfolio, the shares and purchase price are updated.
     */
    @Transactional
    public PortfolioResponse addHolding(Long userId, Long portfolioId, AddHoldingRequest request) {
        Portfolio portfolio = loadPortfolioForUser(portfolioId, userId);

        String normalizedTicker = request.ticker().toUpperCase();

        PortfolioHolding holding = holdingRepository
                .findByPortfolioIdAndTicker(portfolioId, normalizedTicker)
                .map(existing -> {
                    log.info("Updating existing holding for ticker '{}' in portfolio {}", normalizedTicker, portfolioId);
                    existing.setShares(request.shares());
                    existing.setPurchasePrice(request.purchasePrice());
                    return existing;
                })
                .orElseGet(() -> {
                    log.info("Adding new holding for ticker '{}' to portfolio {}", normalizedTicker, portfolioId);
                    return PortfolioHolding.builder()
                            .portfolio(portfolio)
                            .ticker(normalizedTicker)
                            .shares(request.shares())
                            .purchasePrice(request.purchasePrice())
                            .build();
                });

        holdingRepository.save(holding);

        return getPortfolio(userId, portfolioId);
    }

    /**
     * Retrieves a single portfolio with enriched holding data (current prices, gain/loss).
     */
    @Transactional(readOnly = true)
    public PortfolioResponse getPortfolio(Long userId, Long portfolioId) {
        Portfolio portfolio = loadPortfolioForUser(portfolioId, userId);
        List<PortfolioHolding> holdings = holdingRepository.findByPortfolioId(portfolioId);
        List<HoldingDto> holdingDtos = enrichHoldings(holdings);
        return toPortfolioResponse(portfolio, holdingDtos);
    }

    /**
     * Retrieves all portfolios for the given user, enriched with current market data.
     */
    @Transactional(readOnly = true)
    public List<PortfolioResponse> getUserPortfolios(Long userId) {
        loadUser(userId); // validate user exists
        List<Portfolio> portfolios = portfolioRepository.findByUserId(userId);
        log.info("Found {} portfolios for user id={}", portfolios.size(), userId);

        List<PortfolioResponse> responses = new ArrayList<>();
        for (Portfolio portfolio : portfolios) {
            List<PortfolioHolding> holdings = holdingRepository.findByPortfolioId(portfolio.getId());
            List<HoldingDto> holdingDtos = enrichHoldings(holdings);
            responses.add(toPortfolioResponse(portfolio, holdingDtos));
        }
        return responses;
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private List<HoldingDto> enrichHoldings(List<PortfolioHolding> holdings) {
        List<HoldingDto> dtos = new ArrayList<>();

        for (PortfolioHolding holding : holdings) {
            Double currentPrice = null;
            try {
                JsonNode result = yahooFinanceClient.fetchQuoteData(holding.getTicker());
                currentPrice = yahooFinanceClient.getCurrentPrice(result);
            } catch (Exception e) {
                log.warn("Could not fetch current price for ticker '{}': {}", holding.getTicker(), e.getMessage());
            }

            double purchasePriceD = holding.getPurchasePrice().doubleValue();
            double sharesD = holding.getShares().doubleValue();

            Double totalValue = null;
            Double gainLoss = null;
            Double gainLossPercent = null;

            if (currentPrice != null) {
                totalValue = currentPrice * sharesD;
                double costBasis = purchasePriceD * sharesD;
                gainLoss = totalValue - costBasis;
                gainLossPercent = (purchasePriceD != 0)
                        ? ((currentPrice - purchasePriceD) / purchasePriceD) * 100.0
                        : null;
            }

            dtos.add(new HoldingDto(
                    holding.getTicker(),
                    holding.getShares(),
                    holding.getPurchasePrice(),
                    currentPrice,
                    totalValue,
                    gainLoss,
                    gainLossPercent
            ));
        }

        return dtos;
    }

    private PortfolioResponse toPortfolioResponse(Portfolio portfolio, List<HoldingDto> holdingDtos) {
        double totalValue = holdingDtos.stream()
                .filter(h -> h.totalValue() != null)
                .mapToDouble(HoldingDto::totalValue)
                .sum();

        double totalCostBasis = holdingDtos.stream()
                .mapToDouble(h -> h.purchasePrice().doubleValue() * h.shares().doubleValue())
                .sum();

        double totalGainLoss = totalValue - totalCostBasis;
        Double totalGainLossPercent = totalCostBasis != 0
                ? (totalGainLoss / totalCostBasis) * 100.0
                : null;

        return new PortfolioResponse(
                portfolio.getId(),
                portfolio.getName(),
                portfolio.getCreatedAt(),
                holdingDtos,
                totalValue,
                totalGainLoss,
                totalGainLossPercent
        );
    }

    private User loadUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    private Portfolio loadPortfolioForUser(Long portfolioId, Long userId) {
        return portfolioRepository.findByIdAndUserId(portfolioId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Portfolio not found with id " + portfolioId + " for the current user"));
    }
}
