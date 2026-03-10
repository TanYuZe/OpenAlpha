package com.openalpha.dto;

import java.util.List;

public record AiAnalysisResponse(
        String ticker,
        int growthScore,
        int profitabilityScore,
        int valuationScore,
        int overallScore,
        String summary,
        String recommendation,
        List<String> strengths,
        List<String> weaknesses
) {
}
