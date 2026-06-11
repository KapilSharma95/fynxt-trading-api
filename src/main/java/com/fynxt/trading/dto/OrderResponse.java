package com.fynxt.trading.dto;

import com.fynxt.trading.domain.Order;
import com.fynxt.trading.domain.OrderSide;
import com.fynxt.trading.domain.OrderStatus;

import java.time.LocalDateTime;

public record OrderResponse(
        Long id,
        String traderId,
        String stock,
        String sector,
        Integer quantity,
        OrderSide side,
        OrderStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getTraderId(),
                order.getStock(),
                order.getSector(),
                order.getQuantity(),
                order.getSide(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
