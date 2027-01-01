package com.relay.backend.exception;

import org.springframework.http.HttpStatus;

public class NotFoundException extends ApiException{

    public NotFoundException(String message) {
        super(message, "resource_not_found", HttpStatus.NOT_FOUND);
    }
}
