package com.openalpha.exception;

import org.springframework.http.HttpStatus;

public class AccessDeniedException extends OpenAlphaException {

    public AccessDeniedException(String message) {
        super(message, HttpStatus.FORBIDDEN);
    }

    public AccessDeniedException() {
        super("Access denied: you do not have permission to perform this action", HttpStatus.FORBIDDEN);
    }
}
