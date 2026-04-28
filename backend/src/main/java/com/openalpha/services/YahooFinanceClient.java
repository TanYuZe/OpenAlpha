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

import com.openalpha.dto.NewsItemDto;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class YahooFinanceClient {

    private static final String QUOTE_SUMMARY_MODULES =
            "price,financialData,defaultKeyStatistics,summaryDetail,assetProfile,incomeStatementHistory,cashflowStatementHistory";

    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    private static final Pattern CRUMB_PATTERN =
            Pattern.compile("\"crumb\":\"([^\"]+)\"");

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.yahoo.finance.base-url}")
    private String baseUrl;

    private volatile String cachedCrumb;
    private volatile String cachedCookie;

    // -------------------------------------------------------------------------
    // Crumb / cookie management
    // -------------------------------------------------------------------------

    private synchronized void refreshCrumb() {
        try {
            log.info("Refreshing Yahoo Finance session cookie and crumb...");

            // Step 1: Load finance.yahoo.com to get session cookies AND the embedded crumb
            HttpHeaders headers = new HttpHeaders();
            headers.set(HttpHeaders.USER_AGENT, USER_AGENT);
            headers.set(HttpHeaders.ACCEPT, "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            headers.set(HttpHeaders.ACCEPT_LANGUAGE, "en-US,en;q=0.9");

            ResponseEntity<String> pageResp = restTemplate.exchange(
                    "https://finance.yahoo.com",
                    HttpMethod.GET, new HttpEntity<>(headers), String.class);

            // Collect all cookies (A1, A3, A1S) into a single Cookie header value
            List<String> setCookies = pageResp.getHeaders().get(HttpHeaders.SET_COOKIE);
            List<String> cookieParts = new ArrayList<>();
            if (setCookies != null) {
                for (String c : setCookies) {
                    String nameValue = c.split(";")[0]; // e.g. "A3=d=AQA..."
                    cookieParts.add(nameValue);
                }
            }
            if (cookieParts.isEmpty()) {
                log.warn("Could not obtain cookies from finance.yahoo.com");
                return;
            }
            cachedCookie = String.join("; ", cookieParts);

            // Step 2: Extract the crumb from the page HTML (embedded as "crumb":"<value>")
            String body = pageResp.getBody();
            if (body != null) {
                Matcher m = CRUMB_PATTERN.matcher(body);
                if (m.find()) {
                    // Yahoo escapes forward-slashes as \/ in JSON — unescape them
                    cachedCrumb = m.group(1).replace("\\/", "/");
                    log.info("Yahoo Finance crumb refreshed from page HTML: {}", cachedCrumb);
                    return;
                }
            }

            log.warn("Could not find crumb in finance.yahoo.com page HTML");

        } catch (Exception e) {
            log.error("Failed to refresh Yahoo Finance crumb: {}", e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Public data fetch
    // -------------------------------------------------------------------------

    public JsonNode fetchQuoteData(String ticker) {
        if (cachedCrumb == null) {
            refreshCrumb();
        }
        return doFetch(ticker, true);
    }

    private JsonNode doFetch(String ticker, boolean retryOnUnauthorized) {
        String crumbParam = "";
        if (cachedCrumb != null) {
            crumbParam = "&crumb=" + URLEncoder.encode(cachedCrumb, StandardCharsets.UTF_8);
        }
        String url = baseUrl + "/v10/finance/quoteSummary/" + ticker.toUpperCase()
                + "?modules=" + QUOTE_SUMMARY_MODULES + crumbParam;

        log.info("Fetching Yahoo Finance data for ticker: {}", ticker);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set(HttpHeaders.USER_AGENT, USER_AGENT);
            headers.set(HttpHeaders.ACCEPT, "application/json");
            if (cachedCookie != null) {
                headers.set(HttpHeaders.COOKIE, cachedCookie);
            }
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
            if (e.getStatusCode().value() == 401 && retryOnUnauthorized) {
                log.warn("Received 401 for ticker {}; refreshing crumb and retrying once", ticker);
                refreshCrumb();
                return doFetch(ticker, false);
            }
            log.error("HTTP client error fetching data for ticker {}: status={}, body={}",
                    ticker, e.getStatusCode(), e.getResponseBodyAsString());
            throw StockDataException.forTicker(ticker, e);
        } catch (ResourceAccessException e) {
            log.error("Network error fetching data for ticker {}: {}", ticker, e.getMessage());
            throw new StockDataException("Network error while fetching data for ticker: " + ticker
                    + ". Please check your internet connection.", e);
        } catch (Exception e) {
            log.error("Unexpected error fetching data for ticker {}: {}", ticker, e.getMessage(), e);
            throw StockDataException.forTicker(ticker, e);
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
        Double v = getDoubleFromNode(result, "summaryDetail", "trailingPE", "raw");
        if (v == null) v = getDoubleFromNode(result, "defaultKeyStatistics", "trailingPE", "raw");
        return v;
    }

    public Double getForwardPE(JsonNode result) {
        Double v = getDoubleFromNode(result, "summaryDetail", "forwardPE", "raw");
        if (v == null) v = getDoubleFromNode(result, "defaultKeyStatistics", "forwardPE", "raw");
        return v;
    }

    public Double getTrailingEps(JsonNode result) {
        return getDoubleFromNode(result, "defaultKeyStatistics", "trailingEps", "raw");
    }

    public Double getPegRatio(JsonNode result) {
        return getDoubleFromNode(result, "defaultKeyStatistics", "pegRatio", "raw");
    }

    public Double getPriceToBook(JsonNode result) {
        return getDoubleFromNode(result, "defaultKeyStatistics", "priceToBook", "raw");
    }

    public Double getBeta(JsonNode result) {
        Double v = getDoubleFromNode(result, "summaryDetail", "beta", "raw");
        if (v == null) v = getDoubleFromNode(result, "defaultKeyStatistics", "beta", "raw");
        return v;
    }

    public Double getTargetMeanPrice(JsonNode result) {
        return getDoubleFromNode(result, "financialData", "targetMeanPrice", "raw");
    }

    public Long getTotalRevenue(JsonNode result) {
        return getLongFromNode(result, "financialData", "totalRevenue", "raw");
    }

    public Long getGrossProfit(JsonNode result) {
        return getLongFromNode(result, "financialData", "grossProfits", "raw");
    }

    public Long getFullTimeEmployees(JsonNode result) {
        return getLongFromNode(result, "assetProfile", "fullTimeEmployees");
    }

    public String getSector(JsonNode result) {
        JsonNode node = result.path("assetProfile").path("sector");
        if (node.isMissingNode() || node.isNull()) return null;
        String s = node.asText(null);
        return (s == null || s.isBlank()) ? null : s;
    }

    public Double getDividendYield(JsonNode result) {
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

    public Long getFreeCashFlow(JsonNode result) {
        return getLongFromNode(result, "financialData", "freeCashflow", "raw");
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
    // News data fetch
    // -------------------------------------------------------------------------

    public List<NewsItemDto> fetchNews(String ticker) {
        if (cachedCrumb == null) {
            refreshCrumb();
        }
        String url = "https://query1.finance.yahoo.com/v1/finance/search?q="
                + URLEncoder.encode(ticker.toUpperCase(), StandardCharsets.UTF_8)
                + "&newsCount=50&quotesCount=0&enableFuzzyQuery=false";

        log.info("Fetching news for ticker: {}", ticker);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set(HttpHeaders.USER_AGENT, USER_AGENT);
            headers.set(HttpHeaders.ACCEPT, "application/json");
            if (cachedCookie != null) {
                headers.set(HttpHeaders.COOKIE, cachedCookie);
            }
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);

            if (response.getBody() == null) {
                return List.of();
            }

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode newsArray = root.path("news");

            List<NewsItemDto> items = new ArrayList<>();
            if (!newsArray.isMissingNode() && newsArray.isArray()) {
                for (JsonNode n : newsArray) {
                    String uuid      = n.path("uuid").asText(null);
                    String title     = n.path("title").asText(null);
                    String publisher = n.path("publisher").asText(null);
                    String link      = n.path("link").asText(null);
                    Long   pubTime   = n.path("providerPublishTime").isNumber()
                                        ? n.path("providerPublishTime").asLong() : null;

                    // Pull first thumbnail URL if available
                    String thumbnail = null;
                    JsonNode resolutions = n.path("thumbnail").path("resolutions");
                    if (resolutions.isArray() && resolutions.size() > 0) {
                        thumbnail = resolutions.get(0).path("url").asText(null);
                    }

                    if (title != null && link != null) {
                        items.add(new NewsItemDto(uuid, title, publisher, link, pubTime, thumbnail));
                    }
                }
            }
            return items;

        } catch (HttpClientErrorException e) {
            log.warn("HTTP error fetching news for ticker {}: {}", ticker, e.getStatusCode());
            return List.of();
        } catch (Exception e) {
            log.error("Error fetching news for ticker {}: {}", ticker, e.getMessage());
            return List.of();
        }
    }

    // -------------------------------------------------------------------------
    // Safe JSON navigation helpers
    // -------------------------------------------------------------------------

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
