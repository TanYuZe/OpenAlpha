package com.openalpha.dto;

public record StockDataDto(
        String ticker,
        String companyName,
        Double currentPrice,
        Double previousClose,
        Double priceChange,
        Double priceChangePercent,
        Long marketCap,
        Double peRatio,
        Double forwardPE,
        Double revenueGrowth,
        Double profitMargin,
        Double dividendYield,
        Long volume,
        Double fiftyTwoWeekHigh,
        Double fiftyTwoWeekLow
) {
}
