package com.relay.backend.exception;

import org.springframework.http.HttpStatus;

public class InvalidDefinitionException extends ApiException{

    public InvalidDefinitionException(String message) {
        super(message, "invalid_definition", HttpStatus.UNPROCESSABLE_CONTENT);
    }
}
