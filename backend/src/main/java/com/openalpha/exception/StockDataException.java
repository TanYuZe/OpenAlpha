package com.openalpha.exception;

import org.springframework.http.HttpStatus;

public class StockDataException extends OpenAlphaException {

    public StockDataException(String message) {
        super(message, HttpStatus.SERVICE_UNAVAILABLE);
    }

    public StockDataException(String message, Throwable cause) {
        super(message, HttpStatus.SERVICE_UNAVAILABLE, cause);
    }

    public StockDataException(String ticker, Throwable cause) {
        super("Failed to fetch stock data for ticker: " + ticker + ". The data provider may be temporarily unavailable.", HttpStatus.SERVICE_UNAVAILABLE, cause);
    }
}
