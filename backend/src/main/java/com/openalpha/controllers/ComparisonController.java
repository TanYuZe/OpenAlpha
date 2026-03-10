package com.openalpha.controllers;

import com.openalpha.dto.ErrorResponse;
import com.openalpha.dto.StockDataDto;
import com.openalpha.services.StockDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/compare")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
@Slf4j
public class ComparisonController {

    private static final int MAX_TICKERS = 5;

    private final StockDataService stockDataService;

    /**
     * Compares up to 5 stocks side-by-side using real-time market data.
     *
     * @param tickers a list of stock ticker symbols to compare (max 5)
     * @return 200 OK with a list of StockDataDto objects in the same order as tickers
     */
    @GetMapping("/")
    public ResponseEntity<?> compareStocks(@RequestParam List<String> tickers) {
        log.info("GET /compare/ - tickers={}", tickers);

        if (tickers == null || tickers.isEmpty()) {
            ErrorResponse error = new ErrorResponse(
                    HttpStatus.BAD_REQUEST.value(),
                    "At least one ticker symbol is required.",
                    "/compare/",
                    LocalDateTime.now()
            );
            return ResponseEntity.badRequest().body(error);
        }

        if (tickers.size() > MAX_TICKERS) {
            ErrorResponse error = new ErrorResponse(
                    HttpStatus.BAD_REQUEST.value(),
                    "A maximum of " + MAX_TICKERS + " tickers can be compared at once. "
                            + "Received " + tickers.size() + " tickers.",
                    "/compare/",
                    LocalDateTime.now()
            );
            return ResponseEntity.badRequest().body(error);
        }

        // Validate that tickers are non-blank
        for (String ticker : tickers) {
            if (ticker == null || ticker.isBlank()) {
                ErrorResponse error = new ErrorResponse(
                        HttpStatus.BAD_REQUEST.value(),
                        "Ticker symbols must not be blank.",
                        "/compare/",
                        LocalDateTime.now()
                );
                return ResponseEntity.badRequest().body(error);
            }
        }

        List<StockDataDto> results = stockDataService.getStockDataBatch(tickers);
        return ResponseEntity.ok(results);
    }
}
