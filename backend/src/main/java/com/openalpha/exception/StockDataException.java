package com.openalpha.exception;

import org.springframework.http.HttpStatus;

public class StockDataException extends OpenAlphaException {

    public StockDataException(String message) {
        super(message, HttpStatus.SERVICE_UNAVAILABLE);
    }

    public StockDataException(String message, Throwable cause) {
        super(message, HttpStatus.SERVICE_UNAVAILABLE, cause);
    }

    public static StockDataException forTicker(String ticker, Throwable cause) {
        return new StockDataException("Failed to fetch stock data for ticker: " + ticker
                + ". The data provider may be temporarily unavailable.", cause);
    }
}
