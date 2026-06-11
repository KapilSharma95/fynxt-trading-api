package com.fynxt.trading.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an order state transition is illegal
 * (e.g. trying to fill an already-CANCELLED order).
 */
public class OrderStateException extends BusinessException {
    private static final long serialVersionUID = 1L;

	public OrderStateException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
