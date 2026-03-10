package com.openalpha.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.openalpha.dto.FinancialDataDto;
import com.openalpha.dto.StockDataDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class StockDataService {

    private final YahooFinanceClient yahooFinanceClient;

    /**
     * Fetches comprehensive quote data for a single ticker and maps it to StockDataDto.
     */
    public StockDataDto getStockData(String ticker) {
        log.info("Fetching stock data for ticker: {}", ticker);
        JsonNode result = yahooFinanceClient.fetchQuoteData(ticker);
        return buildStockDataDto(ticker.toUpperCase(), result);
    }

    /**
     * Fetches historical financial statements for a ticker.
     */
    public FinancialDataDto getFinancialData(String ticker) {
        log.info("Fetching financial data for ticker: {}", ticker);
        JsonNode result = yahooFinanceClient.fetchQuoteData(ticker);

        List<FinancialDataDto.YearlyFinancial> incomeStatement = buildIncomeStatement(result);
        List<FinancialDataDto.YearlyFinancial> cashFlowStatement = buildCashFlowStatement(result);

        return new FinancialDataDto(ticker.toUpperCase(), incomeStatement, cashFlowStatement);
    }

    /**
     * Fetches stock data for multiple tickers in sequence.
     * Partial failures are logged and skipped so one bad ticker does not fail the entire batch.
     */
    public List<StockDataDto> getStockDataBatch(List<String> tickers) {
        log.info("Fetching batch stock data for {} tickers", tickers.size());
        List<StockDataDto> results = new ArrayList<>();

        for (String ticker : tickers) {
            try {
                results.add(getStockData(ticker));
            } catch (Exception e) {
                log.warn("Failed to fetch data for ticker '{}' in batch request: {}", ticker, e.getMessage());
            }
        }

        return results;
    }

    // -------------------------------------------------------------------------
    // Private mapping helpers
    // -------------------------------------------------------------------------

    private StockDataDto buildStockDataDto(String ticker, JsonNode result) {
        Double currentPrice = yahooFinanceClient.getCurrentPrice(result);
        Double previousClose = yahooFinanceClient.getPreviousClose(result);

        Double priceChange = null;
        Double priceChangePercent = null;
        if (currentPrice != null && previousClose != null && previousClose != 0) {
            priceChange = currentPrice - previousClose;
            priceChangePercent = (priceChange / previousClose) * 100.0;
        }

        return new StockDataDto(
                ticker,
                yahooFinanceClient.getCompanyName(result),
                currentPrice,
                previousClose,
                priceChange,
                priceChangePercent,
                yahooFinanceClient.getMarketCap(result),
                yahooFinanceClient.getTrailingPE(result),
                yahooFinanceClient.getForwardPE(result),
                yahooFinanceClient.getRevenueGrowth(result),
                yahooFinanceClient.getProfitMargins(result),
                yahooFinanceClient.getDividendYield(result),
                yahooFinanceClient.getVolume(result),
                yahooFinanceClient.getFiftyTwoWeekHigh(result),
                yahooFinanceClient.getFiftyTwoWeekLow(result)
        );
    }

    private List<FinancialDataDto.YearlyFinancial> buildIncomeStatement(JsonNode result) {
        List<FinancialDataDto.YearlyFinancial> statements = new ArrayList<>();
        JsonNode historyArray = yahooFinanceClient.getIncomeStatementHistory(result);

        if (historyArray == null || historyArray.isMissingNode()) {
            return statements;
        }

        for (JsonNode entry : historyArray) {
            int year = extractYearFromEndDate(entry);
            Long revenue = yahooFinanceClient.getLongFromNode(entry, "totalRevenue", "raw");
            Long netIncome = yahooFinanceClient.getLongFromNode(entry, "netIncome", "raw");
            Double eps = yahooFinanceClient.getDoubleFromNode(entry, "basicEPS", "raw");

            statements.add(new FinancialDataDto.YearlyFinancial(
                    year,
                    revenue,
                    netIncome,
                    null,   // freeCashFlow not in income statement
                    eps,
                    null    // ROIC requires balance sheet data not available here
            ));
        }

        return statements;
    }

    private List<FinancialDataDto.YearlyFinancial> buildCashFlowStatement(JsonNode result) {
        List<FinancialDataDto.YearlyFinancial> statements = new ArrayList<>();
        JsonNode cashflowArray = yahooFinanceClient.getCashflowStatements(result);

        if (cashflowArray == null || cashflowArray.isMissingNode()) {
            return statements;
        }

        for (JsonNode entry : cashflowArray) {
            int year = extractYearFromEndDate(entry);
            Long freeCashFlow = yahooFinanceClient.getLongFromNode(entry, "freeCashFlow", "raw");

            statements.add(new FinancialDataDto.YearlyFinancial(
                    year,
                    null,
                    null,
                    freeCashFlow,
                    null,
                    null
            ));
        }

        return statements;
    }

    private int extractYearFromEndDate(JsonNode entry) {
        Long endDateEpoch = yahooFinanceClient.getLongFromNode(entry, "endDate", "raw");
        if (endDateEpoch != null) {
            return Instant.ofEpochSecond(endDateEpoch)
                    .atZone(ZoneId.of("UTC"))
                    .getYear();
        }
        return 0;
    }
}
