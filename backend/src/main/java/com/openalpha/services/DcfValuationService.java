package com.openalpha.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.openalpha.dto.DcfRequest;
import com.openalpha.dto.DcfResponse;
import com.openalpha.exception.StockDataException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DcfValuationService {

    private final YahooFinanceClient yahooFinanceClient;

    /**
     * Performs a Discounted Cash Flow (DCF) valuation for the given request parameters.
     *
     * <p>Algorithm:
     * <ol>
     *   <li>Obtain base Free Cash Flow (from override or Yahoo Finance)</li>
     *   <li>Project FCF for each forecast year using compound growth</li>
     *   <li>Discount each projected FCF to present value</li>
     *   <li>Calculate terminal value using the Gordon Growth Model</li>
     *   <li>Discount terminal value to present value</li>
     *   <li>Sum all discounted values = enterprise / equity value</li>
     *   <li>Divide by shares outstanding to derive intrinsic value per share</li>
     * </ol>
     */
    public DcfResponse calculateDcf(DcfRequest request) {
        log.info("Running DCF valuation for ticker: {} | growth={} | discount={} | terminal={} | years={}",
                request.ticker(), request.revenueGrowthRate(), request.discountRate(),
                request.terminalGrowthRate(), request.forecastYears());

        validateRates(request);

        JsonNode result = yahooFinanceClient.fetchQuoteData(request.ticker());

        double baseFCF = resolveBaseFCF(request, result);
        Long sharesOutstanding = yahooFinanceClient.getSharesOutstanding(result);
        Double currentPrice = yahooFinanceClient.getCurrentPrice(result);

        if (sharesOutstanding == null || sharesOutstanding <= 0) {
            throw new StockDataException("Shares outstanding data is unavailable for ticker: " + request.ticker()
                    + ". Cannot compute per-share intrinsic value.");
        }
        if (currentPrice == null) {
            throw new StockDataException("Current price data is unavailable for ticker: " + request.ticker());
        }

        // Build year-by-year projections
        List<DcfResponse.YearProjection> projections = new ArrayList<>();
        double sumDiscountedFCF = 0.0;
        double lastYearProjectedFCF = baseFCF;

        for (int year = 1; year <= request.forecastYears(); year++) {
            double projectedFCF = baseFCF * Math.pow(1 + request.revenueGrowthRate(), year);
            double discountFactor = Math.pow(1 + request.discountRate(), year);
            double discountedFCF = projectedFCF / discountFactor;

            projections.add(new DcfResponse.YearProjection(year, projectedFCF, discountedFCF));
            sumDiscountedFCF += discountedFCF;
            lastYearProjectedFCF = projectedFCF;
        }

        // Terminal value using Gordon Growth Model: FCF_n+1 / (r - g)
        double terminalFCF = lastYearProjectedFCF * (1 + request.terminalGrowthRate());
        double terminalValue = terminalFCF / (request.discountRate() - request.terminalGrowthRate());
        double discountedTerminalValue = terminalValue
                / Math.pow(1 + request.discountRate(), request.forecastYears());

        double enterpriseValue = sumDiscountedFCF + discountedTerminalValue;
        double intrinsicValuePerShare = enterpriseValue / sharesOutstanding;

        double marginOfSafety = 0.0;
        if (intrinsicValuePerShare > 0) {
            marginOfSafety = (intrinsicValuePerShare - currentPrice) / intrinsicValuePerShare;
        }

        String verdict = determineVerdict(marginOfSafety);

        log.info("DCF result for {}: intrinsicValue={:.2f}, currentPrice={:.2f}, MoS={:.1f}%, verdict={}",
                request.ticker(), intrinsicValuePerShare, currentPrice, marginOfSafety * 100, verdict);

        return new DcfResponse(
                request.ticker().toUpperCase(),
                intrinsicValuePerShare,
                currentPrice,
                marginOfSafety,
                verdict,
                projections
        );
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private double resolveBaseFCF(DcfRequest request, JsonNode result) {
        if (request.freeCashFlowOverride() != null) {
            log.debug("Using FCF override value: {}", request.freeCashFlowOverride());
            return request.freeCashFlowOverride();
        }

        Long fcfLong = yahooFinanceClient.getFreeCashFlow(result);
        Double fcf = fcfLong != null ? fcfLong.doubleValue() : null;
        if (fcf == null) {
            // Attempt to derive from cash flow statement history (most recent year)
            JsonNode cashflowStatements = yahooFinanceClient.getCashflowStatements(result);
            if (cashflowStatements != null && !cashflowStatements.isEmpty()) {
                Long fcfRaw = yahooFinanceClient.getLongFromNode(
                        cashflowStatements.get(0), "freeCashFlow", "raw");
                if (fcfRaw != null) {
                    log.debug("Resolved FCF from cashflow history: {}", fcfRaw);
                    return fcfRaw.doubleValue();
                }
            }
            throw new StockDataException(
                    "Free Cash Flow data is unavailable for ticker: " + request.ticker()
                            + ". Please provide a freeCashFlowOverride value in the request.");
        }

        log.debug("Using Yahoo Finance FCF: {}", fcf);
        return fcf;
    }

    private void validateRates(DcfRequest request) {
        if (request.discountRate() <= request.terminalGrowthRate()) {
            throw new IllegalArgumentException(
                    "Discount rate (" + request.discountRate()
                            + ") must be greater than terminal growth rate ("
                            + request.terminalGrowthRate()
                            + ") to avoid division by zero or negative terminal value.");
        }
        if (request.discountRate() <= 0) {
            throw new IllegalArgumentException("Discount rate must be positive.");
        }
        if (request.forecastYears() < 1 || request.forecastYears() > 30) {
            throw new IllegalArgumentException("Forecast years must be between 1 and 30.");
        }
    }

    /**
     * Determines valuation verdict based on margin of safety.
     * > 20%: UNDERVALUED, -10% to 20%: FAIRLY_VALUED, < -10%: OVERVALUED
     */
    private String determineVerdict(double marginOfSafety) {
        if (marginOfSafety > 0.20) {
            return "UNDERVALUED";
        } else if (marginOfSafety >= -0.10) {
            return "FAIRLY_VALUED";
        } else {
            return "OVERVALUED";
        }
    }
}
