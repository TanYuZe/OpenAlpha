package com.openalpha.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PortfolioResponse(
        Long id,
        String name,
        LocalDateTime createdAt,
        List<HoldingDto> holdings,
        Double totalValue,
        Double totalGainLoss,
        Double totalGainLossPercent
) {
}
