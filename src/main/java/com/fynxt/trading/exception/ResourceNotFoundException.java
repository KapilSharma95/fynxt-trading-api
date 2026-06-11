package com.fynxt.trading.exception;

import org.springframework.http.HttpStatus;

/** Thrown when a requested resource (order / trader) does not exist. */
public class ResourceNotFoundException extends BusinessException {
    private static final long serialVersionUID = 1L;

	public ResourceNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND);
    }
}
