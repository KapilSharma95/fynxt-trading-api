package com.fynxt.trading.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddPositionRequest(

        @NotBlank(message = "stock is required")
        String stock,

        @NotBlank(message = "sector is required")
        String sector,

        @NotNull(message = "quantity is required")
        @Positive(message = "quantity must be positive")
        Integer quantity
) {}
