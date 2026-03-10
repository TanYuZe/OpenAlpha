package com.openalpha.exception;

import org.springframework.http.HttpStatus;

public class OpenAlphaException extends RuntimeException {

    private final HttpStatus httpStatus;

    public OpenAlphaException(String message, HttpStatus httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public OpenAlphaException(String message, HttpStatus httpStatus, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
