package com.openalpha.dto;

import java.math.BigDecimal;

public record HoldingDto(
        String ticker,
        BigDecimal shares,
        BigDecimal purchasePrice,
        Double currentPrice,
        Double totalValue,
        Double gainLoss,
        Double gainLossPercent
) {
}
