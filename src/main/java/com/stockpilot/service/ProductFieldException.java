package com.stockpilot.service;

import org.springframework.http.HttpStatus;

public class ProductFieldException extends RuntimeException {
    private final String field;
    private final HttpStatus status;

    public ProductFieldException(String field, String message, HttpStatus status) {
        super(message);
        this.field = field;
        this.status = status;
    }

    public String getField() {
        return field;
    }

    public HttpStatus getStatus() {
        return status;
    }
}