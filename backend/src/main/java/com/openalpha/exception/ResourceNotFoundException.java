package com.openalpha.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends OpenAlphaException {

    public ResourceNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND);
    }

    public ResourceNotFoundException(String resourceType, Long id) {
        super(resourceType + " not found with id: " + id, HttpStatus.NOT_FOUND);
    }
}
