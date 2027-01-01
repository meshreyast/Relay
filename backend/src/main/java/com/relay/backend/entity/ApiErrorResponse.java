package com.relay.backend.entity;

public class ApiErrorResponse {

    private ErrorDetail error;

    public ApiErrorResponse(ErrorDetail error) {
        this.error = error;
    }

    public ErrorDetail getError() {
        return error;
    }
}
