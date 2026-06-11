package com.fynxt.trading.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

	@Mock
	private OrderRepository orderRepository;
	@Mock
	private PositionRepository positionRepository;

	@InjectMocks
	private OrderService orderService;

	private static final String TRADER = "T001";
	private static final String STOCK = "AAPL";
	private static final String SECTOR = "TECH";

	// ─── Place Order ─────────────────────────────────────────────────────────

	@Nested
	@DisplayName("placeOrder()")
	class PlaceOrder {

		@Test
		void buy_succeeds_whenUnderPendingLimit() {

			when(orderRepository.findPendingOrdersForUpdate(TRADER)).thenReturn(List.of(new Order(), new Order()));

			when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
				Order o = inv.getArgument(0);
				o.setId(1L);
				return o;
			});

			OrderResponse response = orderService
					.placeOrder(new PlaceOrderRequest(TRADER, STOCK, SECTOR, 50, OrderSide.BUY));

			assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
			verify(orderRepository).save(any(Order.class));
		}

		@Test
		void throws_whenPendingLimitReached() {

			when(orderRepository.findPendingOrdersForUpdate(TRADER))
					.thenReturn(List.of(new Order(), new Order(), new Order()));

			assertThatThrownBy(
					() -> orderService.placeOrder(new PlaceOrderRequest(TRADER, STOCK, SECTOR, 10, OrderSide.BUY)))
					.isInstanceOf(PendingOrderLimitException.class);

			verify(orderRepository, never()).save(any());
		}

		@Test
		void sell_rejected_whenInsufficientHoldings() {

			when(orderRepository.findPendingOrdersForUpdate(TRADER)).thenReturn(Collections.emptyList());

			when(positionRepository.findByTraderIdAndStock(TRADER, STOCK)).thenReturn(Optional.of(position(30)));

			assertThatThrownBy(
					() -> orderService.placeOrder(new PlaceOrderRequest(TRADER, STOCK, SECTOR, 50, OrderSide.SELL)))
					.isInstanceOf(InsufficientHoldingsException.class);
		}

		@Test
		void sell_rejected_whenNoPosition() {

			when(orderRepository.findPendingOrdersForUpdate(TRADER)).thenReturn(Collections.emptyList());

			when(positionRepository.findByTraderIdAndStock(TRADER, STOCK)).thenReturn(Optional.empty());

			assertThatThrownBy(
					() -> orderService.placeOrder(new PlaceOrderRequest(TRADER, STOCK, SECTOR, 10, OrderSide.SELL)))
					.isInstanceOf(InsufficientHoldingsException.class);
		}

		@Test
		@DisplayName("SELL is accepted when holdings are sufficient")
		void sell_accepted_whenSufficientHoldings() {

			when(orderRepository.findPendingOrdersForUpdate(TRADER)).thenReturn(Collections.emptyList());

			when(positionRepository.findByTraderIdAndStock(TRADER, STOCK)).thenReturn(Optional.of(position(100)));

			when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
				Order o = inv.getArgument(0);
				o.setId(2L);
				return o;
			});

			OrderResponse response = orderService
					.placeOrder(new PlaceOrderRequest(TRADER, STOCK, SECTOR, 50, OrderSide.SELL));

			assertThat(response.status()).isEqualTo(OrderStatus.PENDING);

			verify(orderRepository).save(any(Order.class));
		}
	}

	// ─── Fill Order ──────────────────────────────────────────────────────────

	@Nested
	@DisplayName("fillOrder()")
	class FillOrder {

		@Test
		@DisplayName("BUY fill increases portfolio holdings")
		void buy_fill_increasesHoldings() {
			Order order = pendingOrder(OrderSide.BUY, 50);
			when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
			when(positionRepository.findByTraderIdAndStockForUpdate(TRADER, STOCK)).thenReturn(Optional.empty());
			when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

			orderService.fillOrder(1L);

			ArgumentCaptor<Position> captor = ArgumentCaptor.forClass(Position.class);
			verify(positionRepository).save(captor.capture());
			assertThat(captor.getValue().getQuantity()).isEqualTo(50);
		}

		@Test
		@DisplayName("SELL fill decreases portfolio holdings")
		void sell_fill_decreasesHoldings() {
			Order order = pendingOrder(OrderSide.SELL, 30);
			when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
			when(positionRepository.findByTraderIdAndStockForUpdate(TRADER, STOCK))
					.thenReturn(Optional.of(position(100)));
			when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

			orderService.fillOrder(1L);

			ArgumentCaptor<Position> captor = ArgumentCaptor.forClass(Position.class);
			verify(positionRepository).save(captor.capture());
			assertThat(captor.getValue().getQuantity()).isEqualTo(70);
		}

		@Test
		@DisplayName("Throws OrderStateException when trying to fill a CANCELLED order")
		void throws_whenFillingCancelledOrder() {
			Order order = orderWith(OrderStatus.CANCELLED);
			when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

			assertThatThrownBy(() -> orderService.fillOrder(1L)).isInstanceOf(OrderStateException.class)
					.hasMessageContaining("CANCELLED");
		}

		@Test
		@DisplayName("Throws OrderStateException when trying to fill an already FILLED order")
		void throws_whenFillingAlreadyFilledOrder() {
			Order order = orderWith(OrderStatus.FILLED);
			when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

			assertThatThrownBy(() -> orderService.fillOrder(1L)).isInstanceOf(OrderStateException.class);
		}

		@Test
		@DisplayName("Throws ResourceNotFoundException for unknown order id")
		void throws_forUnknownOrderId() {
			when(orderRepository.findById(99L)).thenReturn(Optional.empty());

			assertThatThrownBy(() -> orderService.fillOrder(99L)).isInstanceOf(ResourceNotFoundException.class);
		}
	}

	// ─── Cancel Order ────────────────────────────────────────────────────────

	@Nested
	@DisplayName("cancelOrder()")
	class CancelOrder {

		@Test
		@DisplayName("Cancels a PENDING order successfully")
		void cancels_pendingOrder() {
			Order order = pendingOrder(OrderSide.BUY, 50);
			when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
			when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

			OrderResponse response = orderService.cancelOrder(1L);

			assertThat(response.status()).isEqualTo(OrderStatus.CANCELLED);
		}

		@Test
		@DisplayName("Throws OrderStateException when trying to cancel a FILLED order")
		void throws_whenCancellingFilledOrder() {
			Order order = orderWith(OrderStatus.FILLED);
			when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

			assertThatThrownBy(() -> orderService.cancelOrder(1L)).isInstanceOf(OrderStateException.class)
					.hasMessageContaining("FILLED");
		}
	}

	// ─── Helpers ─────────────────────────────────────────────────────────────

	private Order pendingOrder(OrderSide side, int qty) {
		return Order.builder().id(1L).traderId(TRADER).stock(STOCK).sector(SECTOR).quantity(qty).side(side)
				.status(OrderStatus.PENDING).version(0L).build();
	}

	private Order orderWith(OrderStatus status) {
		return Order.builder().id(1L).traderId(TRADER).stock(STOCK).sector(SECTOR).quantity(50).side(OrderSide.BUY)
				.status(status).version(0L).build();
	}

	private Position position(int qty) {
		return Position.builder().id(1L).traderId(TRADER).stock(STOCK).sector(SECTOR).quantity(qty).build();
	}
}
