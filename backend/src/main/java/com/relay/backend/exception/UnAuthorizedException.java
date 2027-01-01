package com.relay.backend.exception;

import org.springframework.http.HttpStatus;

public class UnAuthorizedException extends ApiException{

    public UnAuthorizedException(String message) {
        super(message, "unauthorized", HttpStatus.UNAUTHORIZED);
    }
}
