package com.relay.backend.entity;

public class ErrorDetail {

    private String message;

    private String code;

    public ErrorDetail(String message, String code) {
        this.message = message;
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public String getCode() {
        return code;
    }
}
