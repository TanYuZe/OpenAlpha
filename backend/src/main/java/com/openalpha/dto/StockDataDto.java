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
        Double eps,
        Double pegRatio,
        Double priceToBook,
        Double beta,
        Double revenueGrowth,
        Double profitMargin,
        Double dividendYield,
        Double targetMeanPrice,
        Long volume,
        Double fiftyTwoWeekHigh,
        Double fiftyTwoWeekLow,
        Long revenue,
        Long grossProfit,
        Long freeCashFlow,
        String sector,
        Long fullTimeEmployees
) {
}
