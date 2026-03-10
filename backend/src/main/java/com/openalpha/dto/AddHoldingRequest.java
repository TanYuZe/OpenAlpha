package com.openalpha.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AddHoldingRequest(
        @NotBlank(message = "Ticker is required")
        String ticker,

        @NotNull(message = "Shares are required")
        @DecimalMin(value = "0.0001", message = "Shares must be greater than 0.0001")
        BigDecimal shares,

        @NotNull(message = "Purchase price is required")
        @DecimalMin(value = "0.01", message = "Purchase price must be at least 0.01")
        BigDecimal purchasePrice
) {
}
