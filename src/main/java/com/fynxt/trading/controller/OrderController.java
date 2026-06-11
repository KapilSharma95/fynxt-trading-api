package com.fynxt.trading.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.fynxt.trading.dto.OrderResponse;
import com.fynxt.trading.dto.PlaceOrderRequest;
import com.fynxt.trading.service.OrderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * REST endpoints for order lifecycle management.
 *
 * POST /api/orders              — place a new order
 * PUT  /api/orders/{id}/fill    — fill a PENDING order
 * PUT  /api/orders/{id}/cancel  — cancel a PENDING order
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

	/** 1 · Place an order. Returns 201 Created with the new order. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        return orderService.placeOrder(request);
    }

    /** 2 · Fill an order. */
    @PutMapping("/{id}/fill")
    public OrderResponse fillOrder(@PathVariable Long id) {
        return orderService.fillOrder(id);
    }

    /** 3 · Cancel an order. */
    @PutMapping("/{id}/cancel")
    public OrderResponse cancelOrder(@PathVariable Long id) {
        return orderService.cancelOrder(id);
    }
}
