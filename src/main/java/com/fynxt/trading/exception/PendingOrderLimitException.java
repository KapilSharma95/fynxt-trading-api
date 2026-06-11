package com.fynxt.trading.exception;

import org.springframework.http.HttpStatus;

/** Thrown when a trader already has 3 PENDING orders. */
public class PendingOrderLimitException extends BusinessException {
    private static final long serialVersionUID = 1L;

	public PendingOrderLimitException(String traderId) {
        super(
            String.format(
                "Trader '%s' already has the maximum of 3 PENDING orders",
                traderId
            ),
            HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
