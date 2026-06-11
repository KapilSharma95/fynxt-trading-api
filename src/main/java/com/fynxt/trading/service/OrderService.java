package com.fynxt.trading.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fynxt.trading.domain.Order;
import com.fynxt.trading.domain.OrderSide;
import com.fynxt.trading.domain.OrderStatus;
import com.fynxt.trading.domain.Position;
import com.fynxt.trading.dto.OrderResponse;
import com.fynxt.trading.dto.PlaceOrderRequest;
import com.fynxt.trading.exception.InsufficientHoldingsException;
import com.fynxt.trading.exception.OrderStateException;
import com.fynxt.trading.exception.PendingOrderLimitException;
import com.fynxt.trading.exception.ResourceNotFoundException;
import com.fynxt.trading.repository.OrderRepository;
import com.fynxt.trading.repository.PositionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Handles all order lifecycle operations.
 *
 * Concurrency strategy ────────────────────── • Place: PESSIMISTIC_WRITE on the
 * pending-count query so concurrent requests for the same trader serialize — no
 * two threads can both see count < 3 and both insert a new order.
 *
 * • Fill / Cancel: @Version (optimistic locking) on Order. The first writer
 * wins; the second gets an OptimisticLockException which the global handler
 * converts to HTTP 409.
 *
 * • Portfolio update: PESSIMISTIC_WRITE on the Position row being mutated so
 * concurrent fills for the same stock don't clobber each other.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

	private static final int MAX_PENDING_ORDERS = 3;

	private final OrderRepository orderRepository;
	private final PositionRepository positionRepository;

	// ─── Place ───────────────────────────────────────────────────────────────

	@Transactional
	public OrderResponse placeOrder(PlaceOrderRequest request) {
		log.info("Placing {} order for trader {} on {}", request.side(), request.traderId(), request.stock());

		enforcePendingLimit(request.traderId());
		validateSellCapacity(request);

		Order saved = orderRepository.save(Order.builder().traderId(request.traderId())
				.stock(request.stock().toUpperCase()).sector(request.sector().toUpperCase())
				.quantity(request.quantity()).side(request.side()).status(OrderStatus.PENDING).build());

		log.info("Order {} created for trader {}", saved.getId(), saved.getTraderId());
		return OrderResponse.from(saved);
	}

	// ─── Fill ────────────────────────────────────────────────────────────────

	@Transactional
	public OrderResponse fillOrder(Long orderId) {
		log.info("Filling order {}", orderId);

		Order order = fetchOrder(orderId);
		requireStatus(order, OrderStatus.PENDING, "fill");

		order.setStatus(OrderStatus.FILLED);
		adjustPortfolio(order);

		Order saved = orderRepository.save(order);
		log.info("Order {} filled", orderId);
		return OrderResponse.from(saved);
	}

	// ─── Cancel ──────────────────────────────────────────────────────────────

	@Transactional
	public OrderResponse cancelOrder(Long orderId) {
		log.info("Cancelling order {}", orderId);

		Order order = fetchOrder(orderId);
		requireStatus(order, OrderStatus.PENDING, "cancel");

		order.setStatus(OrderStatus.CANCELLED);
		Order saved = orderRepository.save(order);
		log.info("Order {} cancelled", orderId);
		return OrderResponse.from(saved);
	}

	// ─── Private helpers ─────────────────────────────────────────────────────
	private void enforcePendingLimit(String traderId) {
		List<Order> pendingOrders = orderRepository.findPendingOrdersForUpdate(traderId);
		if (pendingOrders.size() >= MAX_PENDING_ORDERS) {
			throw new PendingOrderLimitException(traderId);
		}
	}

	private void validateSellCapacity(PlaceOrderRequest req) {
		if (req.side() != OrderSide.SELL)
			return;

		int available = positionRepository.findByTraderIdAndStock(req.traderId(), req.stock().toUpperCase())
				.map(Position::getQuantity).orElse(0);

		if (available < req.quantity()) {
			throw new InsufficientHoldingsException(req.stock(), req.quantity(), available);
		}
	}

	private void adjustPortfolio(Order order) {
		Optional<Position> existing = positionRepository.findByTraderIdAndStockForUpdate(order.getTraderId(),
				order.getStock());

		if (order.getSide() == OrderSide.BUY) {
			Position position = existing.orElseGet(() -> Position.builder().traderId(order.getTraderId())
					.stock(order.getStock()).sector(order.getSector()).quantity(0).build());
			position.setQuantity(position.getQuantity() + order.getQuantity());
			positionRepository.save(position);

		} else { // SELL — holdings were validated at place-time, but re-check for safety
			Position position = existing
					.orElseThrow(() -> new InsufficientHoldingsException(order.getStock(), order.getQuantity(), 0));

			int updated = position.getQuantity() - order.getQuantity();
			if (updated < 0) {
				throw new InsufficientHoldingsException(order.getStock(), order.getQuantity(), position.getQuantity());
			}
			position.setQuantity(updated);
			positionRepository.save(position);
		}
	}

	private Order fetchOrder(Long orderId) {
		return orderRepository.findById(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
	}

	private void requireStatus(Order order, OrderStatus required, String operation) {
		if (order.getStatus() != required) {
			throw new OrderStateException(String.format("Cannot %s order %d — current status is %s, expected %s",
					operation, order.getId(), order.getStatus(), required));
		}
	}
}
