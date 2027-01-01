package com.relay.backend.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends ApiException{

    public ConflictException(String message) {
        super(message, "resource_conflict", HttpStatus.CONFLICT);
    }
}
