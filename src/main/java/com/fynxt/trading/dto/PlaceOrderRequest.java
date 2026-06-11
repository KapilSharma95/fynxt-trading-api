package com.fynxt.trading.dto;

import com.fynxt.trading.domain.OrderSide;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PlaceOrderRequest(

        @NotBlank(message = "traderId is required")
        String traderId,

        @NotBlank(message = "stock is required")
        String stock,

        @NotBlank(message = "sector is required")
        String sector,

        @NotNull(message = "quantity is required")
        @Positive(message = "quantity must be positive")
        Integer quantity,

        @NotNull(message = "side is required (BUY or SELL)")
        OrderSide side
) {}
