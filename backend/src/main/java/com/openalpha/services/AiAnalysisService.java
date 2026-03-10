package com.openalpha.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.openalpha.dto.AiAnalysisResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiAnalysisService {

    private final YahooFinanceClient yahooFinanceClient;

    /**
     * Performs a rule-based quantitative analysis of a stock and returns scored insights.
     */
    public AiAnalysisResponse analyzeStock(String ticker) {
        log.info("Running AI analysis for ticker: {}", ticker);
        JsonNode result = yahooFinanceClient.fetchQuoteData(ticker);

        Double revenueGrowth = yahooFinanceClient.getRevenueGrowth(result);
        Double profitMargin = yahooFinanceClient.getProfitMargins(result);
        Double trailingPE = yahooFinanceClient.getTrailingPE(result);
        Double forwardPE = yahooFinanceClient.getForwardPE(result);

        int growthScore = computeGrowthScore(revenueGrowth);
        int profitabilityScore = computeProfitabilityScore(profitMargin);
        int valuationScore = computeValuationScore(trailingPE, forwardPE, revenueGrowth);

        // Weighted average: growth 35%, profitability 35%, valuation 30%
        int overallScore = (int) Math.round(
                growthScore * 0.35 + profitabilityScore * 0.35 + valuationScore * 0.30
        );

        List<String> strengths = buildStrengths(revenueGrowth, profitMargin, trailingPE, forwardPE,
                growthScore, profitabilityScore, valuationScore);
        List<String> weaknesses = buildWeaknesses(revenueGrowth, profitMargin, trailingPE, forwardPE,
                growthScore, profitabilityScore, valuationScore);

        String summary = buildSummary(ticker.toUpperCase(), overallScore, growthScore,
                profitabilityScore, valuationScore, revenueGrowth, profitMargin);
        String recommendation = buildRecommendation(overallScore);

        return new AiAnalysisResponse(
                ticker.toUpperCase(),
                growthScore,
                profitabilityScore,
                valuationScore,
                overallScore,
                summary,
                recommendation,
                strengths,
                weaknesses
        );
    }

    // -------------------------------------------------------------------------
    // Scoring algorithms
    // -------------------------------------------------------------------------

    /**
     * Scores revenue growth on a 1-10 scale.
     * >= 30%: 9-10, 20-30%: 7-8, 10-20%: 5-6, 5-10%: 3-4, < 5%: 1-2
     */
    private int computeGrowthScore(Double revenueGrowth) {
        if (revenueGrowth == null) {
            log.debug("Revenue growth data unavailable, defaulting growth score to 3");
            return 3;
        }
        if (revenueGrowth >= 0.30) return 10;
        if (revenueGrowth >= 0.25) return 9;
        if (revenueGrowth >= 0.20) return 8;
        if (revenueGrowth >= 0.15) return 7;
        if (revenueGrowth >= 0.10) return 6;
        if (revenueGrowth >= 0.075) return 5;
        if (revenueGrowth >= 0.05)  return 4;
        if (revenueGrowth >= 0.02)  return 3;
        if (revenueGrowth >= 0.0)   return 2;
        return 1; // negative growth
    }

    /**
     * Scores net profit margin on a 1-10 scale.
     * >= 25%: 9-10, 15-25%: 7-8, 5-15%: 5-6, 0-5%: 3-4, < 0%: 1-2
     */
    private int computeProfitabilityScore(Double profitMargin) {
        if (profitMargin == null) {
            log.debug("Profit margin data unavailable, defaulting profitability score to 3");
            return 3;
        }
        if (profitMargin >= 0.30) return 10;
        if (profitMargin >= 0.25) return 9;
        if (profitMargin >= 0.20) return 8;
        if (profitMargin >= 0.15) return 7;
        if (profitMargin >= 0.10) return 6;
        if (profitMargin >= 0.05) return 5;
        if (profitMargin >= 0.02) return 4;
        if (profitMargin >= 0.0)  return 3;
        if (profitMargin >= -0.05) return 2;
        return 1; // significant losses
    }

    /**
     * Scores valuation using PEG ratio logic (P/E divided by growth rate * 100).
     * Lower PEG = better value relative to growth.
     * PEG < 1: 9-10, PEG 1-1.5: 7-8, PEG 1.5-2: 5-6, PEG 2-3: 3-4, PEG > 3: 1-2
     */
    private int computeValuationScore(Double trailingPE, Double forwardPE, Double revenueGrowth) {
        // Use forward PE if trailing is missing
        Double pe = (trailingPE != null) ? trailingPE : forwardPE;

        if (pe == null || pe <= 0) {
            // No P/E data — neutral score
            return 5;
        }

        // Growth as percentage (0.15 -> 15.0) for PEG calculation
        if (revenueGrowth == null || revenueGrowth <= 0) {
            // No growth data — use P/E alone as rough proxy (lower is better)
            if (pe < 10)  return 9;
            if (pe < 15)  return 8;
            if (pe < 20)  return 7;
            if (pe < 25)  return 6;
            if (pe < 30)  return 5;
            if (pe < 40)  return 4;
            if (pe < 50)  return 3;
            if (pe < 70)  return 2;
            return 1;
        }

        double growthPct = revenueGrowth * 100.0;
        double peg = pe / growthPct;

        if (peg < 0.75)  return 10;
        if (peg < 1.0)   return 9;
        if (peg < 1.25)  return 8;
        if (peg < 1.5)   return 7;
        if (peg < 1.75)  return 6;
        if (peg < 2.0)   return 5;
        if (peg < 2.5)   return 4;
        if (peg < 3.0)   return 3;
        if (peg < 4.0)   return 2;
        return 1;
    }

    // -------------------------------------------------------------------------
    // Narrative generation helpers
    // -------------------------------------------------------------------------

    private List<String> buildStrengths(Double revenueGrowth, Double profitMargin,
                                        Double trailingPE, Double forwardPE,
                                        int growthScore, int profitabilityScore, int valuationScore) {
        List<String> strengths = new ArrayList<>();

        if (growthScore >= 7) {
            String growthStr = revenueGrowth != null
                    ? String.format("%.1f%%", revenueGrowth * 100) : "N/A";
            strengths.add("Strong revenue growth of " + growthStr
                    + " demonstrates significant business expansion");
        }
        if (profitabilityScore >= 7) {
            String marginStr = profitMargin != null
                    ? String.format("%.1f%%", profitMargin * 100) : "N/A";
            strengths.add("High profit margin of " + marginStr
                    + " indicates efficient cost management and pricing power");
        }
        if (valuationScore >= 7) {
            strengths.add("Attractive valuation relative to growth (favourable PEG ratio)");
        }
        if (profitabilityScore >= 8 && growthScore >= 8) {
            strengths.add("Combination of high growth and strong margins suggests a durable competitive advantage (moat)");
        }
        if (trailingPE != null && trailingPE < 20 && profitabilityScore >= 5) {
            strengths.add("Trades at a reasonable earnings multiple, offering value to investors");
        }

        if (strengths.isEmpty()) {
            strengths.add("Stable operating business with established market presence");
        }

        return strengths;
    }

    private List<String> buildWeaknesses(Double revenueGrowth, Double profitMargin,
                                         Double trailingPE, Double forwardPE,
                                         int growthScore, int profitabilityScore, int valuationScore) {
        List<String> weaknesses = new ArrayList<>();

        if (growthScore <= 3) {
            String growthStr = revenueGrowth != null
                    ? String.format("%.1f%%", revenueGrowth * 100) : "N/A";
            weaknesses.add("Weak revenue growth of " + growthStr
                    + " may signal slowing demand or market saturation");
        }
        if (profitabilityScore <= 3) {
            String marginStr = profitMargin != null
                    ? String.format("%.1f%%", profitMargin * 100) : "N/A";
            weaknesses.add("Low or negative profit margin of " + marginStr
                    + " raises concerns about long-term sustainability");
        }
        if (valuationScore <= 3) {
            weaknesses.add("Elevated valuation relative to growth may limit upside and increase downside risk");
        }
        if (trailingPE != null && trailingPE > 50) {
            weaknesses.add("High P/E ratio of " + String.format("%.1f", trailingPE)
                    + "x requires sustained strong performance to justify the premium");
        }
        if (growthScore <= 4 && profitabilityScore <= 4) {
            weaknesses.add("Both growth and profitability metrics are below average; fundamental improvement is needed");
        }

        if (weaknesses.isEmpty()) {
            weaknesses.add("Valuation premium leaves limited margin of safety for new investors");
        }

        return weaknesses;
    }

    private String buildSummary(String ticker, int overallScore, int growthScore,
                                int profitabilityScore, int valuationScore,
                                Double revenueGrowth, Double profitMargin) {
        String quality = overallScore >= 8 ? "exceptional" :
                overallScore >= 6 ? "solid" :
                overallScore >= 4 ? "mixed" : "weak";

        String growthDesc = revenueGrowth != null
                ? String.format("revenue growth of %.1f%%", revenueGrowth * 100) : "unavailable growth data";
        String marginDesc = profitMargin != null
                ? String.format("profit margins of %.1f%%", profitMargin * 100) : "unavailable margin data";

        return String.format(
                "%s presents %s fundamentals with an overall score of %d/10. " +
                "The company shows %s and %s. " +
                "Growth scored %d/10, profitability %d/10, and valuation %d/10. " +
                "Investors should consider these metrics in the context of industry benchmarks and macro conditions.",
                ticker, quality, overallScore, growthDesc, marginDesc,
                growthScore, profitabilityScore, valuationScore
        );
    }

    private String buildRecommendation(int overallScore) {
        if (overallScore >= 8)  return "STRONG BUY — High-quality company with compelling fundamentals. Consider a full position.";
        if (overallScore >= 6)  return "BUY — Good fundamentals with reasonable valuation. Consider initiating or building a position.";
        if (overallScore >= 5)  return "HOLD — Adequate fundamentals; monitor for improvement before adding to position.";
        if (overallScore >= 3)  return "UNDERPERFORM — Below-average metrics. Reduce exposure or await fundamental improvement.";
        return "SELL — Weak fundamentals across multiple dimensions. High risk of capital impairment.";
    }
}
