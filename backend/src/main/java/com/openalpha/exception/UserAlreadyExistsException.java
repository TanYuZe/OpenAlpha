package com.openalpha.exception;

import org.springframework.http.HttpStatus;

public class UserAlreadyExistsException extends OpenAlphaException {

    public UserAlreadyExistsException(String email) {
        super("A user with email '" + email + "' already exists", HttpStatus.CONFLICT);
    }
}
