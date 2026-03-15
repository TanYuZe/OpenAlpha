package com.openalpha.dto;

import java.util.List;

public record FinancialDataDto(
        String ticker,
        List<YearlyFinancial> yearlyFinancials
) {
    public record YearlyFinancial(
            int year,
            Long totalRevenue,
            Long grossProfit,
            Long operatingIncome,
            Long netIncome,
            Long operatingCashFlow,
            Long freeCashFlow
    ) {
    }
}
