package com.openalpha.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.openalpha.exception.StockDataException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class YahooFinanceClient {

    private static final String QUOTE_SUMMARY_MODULES =
            "price,financialData,defaultKeyStatistics,incomeStatementHistory,cashflowStatementHistory";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.yahoo.finance.base-url}")
    private String baseUrl;

    /**
     * Fetches the raw quoteSummary result node for a given ticker.
     * Caching note: Annotate with @Cacheable("stockData") and configure
     * a CacheManager with TTL (e.g. 15 min) if spring-boot-starter-cache is on the classpath.
     */
    public JsonNode fetchQuoteData(String ticker) {
        String url = baseUrl + "/v10/finance/quoteSummary/" + ticker.toUpperCase()
                + "?modules=" + QUOTE_SUMMARY_MODULES;

        log.info("Fetching Yahoo Finance data for ticker: {}", ticker);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set(HttpHeaders.USER_AGENT, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
                    + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
            headers.set(HttpHeaders.ACCEPT, "application/json");
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);

            if (response.getBody() == null) {
                throw new StockDataException("Empty response from Yahoo Finance for ticker: " + ticker);
            }

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode quoteSummary = root.path("quoteSummary");

            String error = quoteSummary.path("error").asText(null);
            if (error != null && !error.equals("null") && !error.isEmpty()) {
                throw new StockDataException("Yahoo Finance returned error for ticker '"
                        + ticker + "': " + error);
            }

            JsonNode resultArray = quoteSummary.path("result");
            if (resultArray.isMissingNode() || resultArray.isEmpty()) {
                throw new StockDataException("No data found for ticker: " + ticker
                        + ". The ticker may be invalid.");
            }

            log.debug("Successfully fetched data for ticker: {}", ticker);
            return resultArray.get(0);

        } catch (StockDataException e) {
            throw e;
        } catch (HttpClientErrorException e) {
            log.error("HTTP client error fetching data for ticker {}: status={}, body={}",
                    ticker, e.getStatusCode(), e.getResponseBodyAsString());
            throw new StockDataException(ticker, e);
        } catch (ResourceAccessException e) {
            log.error("Network error fetching data for ticker {}: {}", ticker, e.getMessage());
            throw new StockDataException("Network error while fetching data for ticker: " + ticker
                    + ". Please check your internet connection.", e);
        } catch (Exception e) {
            log.error("Unexpected error fetching data for ticker {}: {}", ticker, e.getMessage(), e);
            throw new StockDataException(ticker, e);
        }
    }

    // -------------------------------------------------------------------------
    // Convenience accessors for structured data fields
    // -------------------------------------------------------------------------

    public Double getCurrentPrice(JsonNode result) {
        return getDoubleFromNode(result, "price", "regularMarketPrice", "raw");
    }

    public Double getPreviousClose(JsonNode result) {
        return getDoubleFromNode(result, "price", "regularMarketPreviousClose", "raw");
    }

    public Long getMarketCap(JsonNode result) {
        return getLongFromNode(result, "price", "marketCap", "raw");
    }

    public Double getRevenueGrowth(JsonNode result) {
        return getDoubleFromNode(result, "financialData", "revenueGrowth", "raw");
    }

    public Double getProfitMargins(JsonNode result) {
        return getDoubleFromNode(result, "financialData", "profitMargins", "raw");
    }

    public Double getTrailingPE(JsonNode result) {
        return getDoubleFromNode(result, "defaultKeyStatistics", "trailingPE", "raw");
    }

    public Double getForwardPE(JsonNode result) {
        return getDoubleFromNode(result, "defaultKeyStatistics", "forwardPE", "raw");
    }

    public Double getDividendYield(JsonNode result) {
        // Try financialData first, then price module
        Double val = getDoubleFromNode(result, "financialData", "dividendYield", "raw");
        if (val == null) {
            val = getDoubleFromNode(result, "summaryDetail", "dividendYield", "raw");
        }
        return val;
    }

    public Long getVolume(JsonNode result) {
        return getLongFromNode(result, "price", "regularMarketVolume", "raw");
    }

    public Double getFiftyTwoWeekHigh(JsonNode result) {
        return getDoubleFromNode(result, "price", "fiftyTwoWeekHigh", "raw");
    }

    public Double getFiftyTwoWeekLow(JsonNode result) {
        return getDoubleFromNode(result, "price", "fiftyTwoWeekLow", "raw");
    }

    public String getCompanyName(JsonNode result) {
        JsonNode price = result.path("price");
        String shortName = price.path("shortName").asText(null);
        if (shortName != null && !shortName.isBlank()) {
            return shortName;
        }
        return price.path("longName").asText(null);
    }

    public Double getFreeCashFlow(JsonNode result) {
        return getDoubleFromNode(result, "financialData", "freeCashflow", "raw");
    }

    public Long getSharesOutstanding(JsonNode result) {
        return getLongFromNode(result, "defaultKeyStatistics", "sharesOutstanding", "raw");
    }

    public JsonNode getIncomeStatementHistory(JsonNode result) {
        return result.path("incomeStatementHistory").path("incomeStatementHistory");
    }

    public JsonNode getCashflowStatements(JsonNode result) {
        return result.path("cashflowStatementHistory").path("cashflowStatements");
    }

    // -------------------------------------------------------------------------
    // Safe JSON navigation helpers
    // -------------------------------------------------------------------------

    /**
     * Safely navigates a nested JsonNode path and returns a Double value,
     * or null if any node in the path is missing or not a number.
     */
    public Double getDoubleFromNode(JsonNode node, String... path) {
        JsonNode current = node;
        for (String key : path) {
            if (current == null || current.isMissingNode() || current.isNull()) {
                return null;
            }
            current = current.path(key);
        }
        if (current == null || current.isMissingNode() || current.isNull() || !current.isNumber()) {
            return null;
        }
        return current.asDouble();
    }

    /**
     * Safely navigates a nested JsonNode path and returns a Long value,
     * or null if any node in the path is missing or not a number.
     */
    public Long getLongFromNode(JsonNode node, String... path) {
        JsonNode current = node;
        for (String key : path) {
            if (current == null || current.isMissingNode() || current.isNull()) {
                return null;
            }
            current = current.path(key);
        }
        if (current == null || current.isMissingNode() || current.isNull() || !current.isNumber()) {
            return null;
        }
        return current.asLong();
    }
}
