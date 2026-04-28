package com.openalpha.controllers;

import com.openalpha.dto.FinancialDataDto;
import com.openalpha.dto.NewsPageDto;
import com.openalpha.dto.StockDataDto;
import com.openalpha.services.StockDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/stocks")
@RequiredArgsConstructor
@Slf4j
public class StockController {

    private final StockDataService stockDataService;

    /**
     * Returns real-time quote data for a given stock ticker.
     *
     * @param ticker the stock ticker symbol (e.g. AAPL, MSFT)
     * @return 200 OK with StockDataDto
     */
    @GetMapping("/{ticker}")
    public ResponseEntity<StockDataDto> getStockData(@PathVariable String ticker) {
        log.info("GET /stocks/{}", ticker);
        StockDataDto data = stockDataService.getStockData(ticker);
        return ResponseEntity.ok(data);
    }

    /**
     * Returns historical financial statement data for a given stock ticker.
     *
     * @param ticker the stock ticker symbol
     * @return 200 OK with FinancialDataDto containing income statement and cash flow history
     */
    @GetMapping("/{ticker}/financials")
    public ResponseEntity<FinancialDataDto> getFinancialData(@PathVariable String ticker) {
        log.info("GET /stocks/{}/financials", ticker);
        FinancialDataDto data = stockDataService.getFinancialData(ticker);
        return ResponseEntity.ok(data);
    }

    @GetMapping("/{ticker}/news")
    public ResponseEntity<NewsPageDto> getNews(
            @PathVariable String ticker,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        log.info("GET /stocks/{}/news page={} size={}", ticker, page, size);
        NewsPageDto result = stockDataService.getNews(ticker, page, size);
        return ResponseEntity.ok(result);
    }
}
