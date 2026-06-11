package com.fynxt.trading.exception;

import org.springframework.http.HttpStatus;

/** Thrown when a SELL order exceeds the trader's current holdings. */
public class InsufficientHoldingsException extends BusinessException {
    private static final long serialVersionUID = 1L;

	public InsufficientHoldingsException(String stock, int required, int available) {
        super(
            String.format(
                "Insufficient holdings for %s: required %d, available %d",
                stock, required, available
            ),
            HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
