package com.openalpha.dto;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotBlank;

public record DcfRequest(
        @NotBlank(message = "Ticker is required")
        String ticker,

        double revenueGrowthRate,

        double discountRate,

        double terminalGrowthRate,

        int forecastYears,

        @Nullable
        Double freeCashFlowOverride
) {
    public DcfRequest {
        if (forecastYears <= 0) {
            forecastYears = 10;
        }
    }
}
