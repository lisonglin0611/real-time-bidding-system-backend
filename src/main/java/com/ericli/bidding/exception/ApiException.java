package com.ericli.bidding.exception;

import org.springframework.http.HttpStatus;

// Base exception for all business-logic errors that should be
// translated into a clean JSON error response instead of a stack trace.
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
