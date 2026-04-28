package com.openalpha.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.openalpha.dto.FinancialDataDto;
import com.openalpha.dto.NewsItemDto;
import com.openalpha.dto.NewsPageDto;
import com.openalpha.dto.StockDataDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class StockDataService {

    private final YahooFinanceClient yahooFinanceClient;

    public StockDataDto getStockData(String ticker) {
        log.info("Fetching stock data for ticker: {}", ticker);
        JsonNode result = yahooFinanceClient.fetchQuoteData(ticker);
        return buildStockDataDto(ticker.toUpperCase(), result);
    }

    public FinancialDataDto getFinancialData(String ticker) {
        log.info("Fetching financial data for ticker: {}", ticker);
        JsonNode result = yahooFinanceClient.fetchQuoteData(ticker);
        return new FinancialDataDto(ticker.toUpperCase(), buildYearlyFinancials(result));
    }

    public NewsPageDto getNews(String ticker, int page, int size) {
        log.info("Fetching news for ticker: {}, page={}, size={}", ticker, page, size);
        List<NewsItemDto> all = yahooFinanceClient.fetchNews(ticker);
        int total = all.size();
        int totalPages = size > 0 ? (int) Math.ceil((double) total / size) : 0;
        int from = Math.min(page * size, total);
        int to   = Math.min(from + size, total);
        List<NewsItemDto> pageContent = all.subList(from, to);
        return new NewsPageDto(pageContent, page, size, total, totalPages);
    }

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
        Double currentPrice   = yahooFinanceClient.getCurrentPrice(result);
        Double previousClose  = yahooFinanceClient.getPreviousClose(result);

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
                yahooFinanceClient.getTrailingEps(result),
                yahooFinanceClient.getPegRatio(result),
                yahooFinanceClient.getPriceToBook(result),
                yahooFinanceClient.getBeta(result),
                yahooFinanceClient.getRevenueGrowth(result),
                yahooFinanceClient.getProfitMargins(result),
                yahooFinanceClient.getDividendYield(result),
                yahooFinanceClient.getTargetMeanPrice(result),
                yahooFinanceClient.getVolume(result),
                yahooFinanceClient.getFiftyTwoWeekHigh(result),
                yahooFinanceClient.getFiftyTwoWeekLow(result),
                yahooFinanceClient.getTotalRevenue(result),
                yahooFinanceClient.getGrossProfit(result),
                yahooFinanceClient.getFreeCashFlow(result),
                yahooFinanceClient.getSector(result),
                yahooFinanceClient.getFullTimeEmployees(result)
        );
    }

    /**
     * Merges income statement and cash flow history into a single list keyed by year.
     */
    private List<FinancialDataDto.YearlyFinancial> buildYearlyFinancials(JsonNode result) {
        Map<Integer, long[]> byYear = new HashMap<>();
        // indices: 0=totalRevenue, 1=grossProfit, 2=operatingIncome, 3=netIncome, 4=operatingCashFlow, 5=freeCashFlow

        JsonNode incomeArray = yahooFinanceClient.getIncomeStatementHistory(result);
        if (incomeArray != null && !incomeArray.isMissingNode()) {
            for (JsonNode entry : incomeArray) {
                int year = extractYear(entry);
                if (year == 0) continue;
                long[] row = byYear.computeIfAbsent(year, k -> new long[6]);
                Long v;
                v = yahooFinanceClient.getLongFromNode(entry, "totalRevenue", "raw");       if (v != null) row[0] = v;
                v = yahooFinanceClient.getLongFromNode(entry, "grossProfit", "raw");        if (v != null) row[1] = v;
                v = yahooFinanceClient.getLongFromNode(entry, "ebit", "raw");               if (v != null) row[2] = v;
                v = yahooFinanceClient.getLongFromNode(entry, "netIncome", "raw");          if (v != null) row[3] = v;
            }
        }

        JsonNode cashflowArray = yahooFinanceClient.getCashflowStatements(result);
        if (cashflowArray != null && !cashflowArray.isMissingNode()) {
            for (JsonNode entry : cashflowArray) {
                int year = extractYear(entry);
                if (year == 0) continue;
                long[] row = byYear.computeIfAbsent(year, k -> new long[6]);
                Long v;
                v = yahooFinanceClient.getLongFromNode(entry, "totalCashFromOperatingActivities", "raw"); if (v != null) row[4] = v;
                v = yahooFinanceClient.getLongFromNode(entry, "freeCashFlow", "raw");                      if (v != null) row[5] = v;
            }
        }

        return byYear.entrySet().stream()
                .sorted(Map.Entry.<Integer, long[]>comparingByKey().reversed())
                .map(e -> {
                    long[] r = e.getValue();
                    return new FinancialDataDto.YearlyFinancial(
                            e.getKey(),
                            r[0] != 0 ? r[0] : null,
                            r[1] != 0 ? r[1] : null,
                            r[2] != 0 ? r[2] : null,
                            r[3] != 0 ? r[3] : null,
                            r[4] != 0 ? r[4] : null,
                            r[5] != 0 ? r[5] : null
                    );
                })
                .collect(java.util.stream.Collectors.toList());
    }

    private int extractYear(JsonNode entry) {
        Long epoch = yahooFinanceClient.getLongFromNode(entry, "endDate", "raw");
        if (epoch != null) {
            return Instant.ofEpochSecond(epoch).atZone(ZoneId.of("UTC")).getYear();
        }
        return 0;
    }
}
