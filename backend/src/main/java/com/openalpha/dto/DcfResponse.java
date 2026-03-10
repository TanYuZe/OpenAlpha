package com.openalpha.dto;

import java.util.List;

public record DcfResponse(
        String ticker,
        double intrinsicValue,
        double currentPrice,
        double marginOfSafety,
        String verdict,
        List<YearProjection> projections
) {
    public record YearProjection(
            int year,
            double projectedFCF,
            double discountedFCF
    ) {
    }
}
