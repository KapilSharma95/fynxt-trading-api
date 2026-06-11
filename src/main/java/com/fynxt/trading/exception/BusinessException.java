package com.fynxt.trading.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class for all domain exceptions.
 *
 * Each subclass declares its own HTTP status so the global handler can
 * translate them uniformly without a chain of instanceof checks.
 */
public abstract class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;
	private final HttpStatus httpStatus;

    protected BusinessException(String message, HttpStatus httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
