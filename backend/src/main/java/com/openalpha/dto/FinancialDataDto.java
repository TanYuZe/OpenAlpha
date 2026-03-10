package com.openalpha.dto;

import java.util.List;

public record FinancialDataDto(
        String ticker,
        List<YearlyFinancial> incomeStatement,
        List<YearlyFinancial> cashFlowStatement
) {
    public record YearlyFinancial(
            int year,
            Long revenue,
            Long netIncome,
            Long freeCashFlow,
            Double eps,
            Double roic
    ) {
    }
}
