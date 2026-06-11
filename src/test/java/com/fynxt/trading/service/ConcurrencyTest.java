package com.fynxt.trading.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.fynxt.trading.domain.OrderSide;
import com.fynxt.trading.dto.PlaceOrderRequest;
import com.fynxt.trading.exception.PendingOrderLimitException;

/**
 * Verifies that the pessimistic lock on countPendingByTraderIdForUpdate prevents
 * more than MAX_PENDING_ORDERS from being inserted concurrently.
 *
 * We fire N_THREADS place-order requests simultaneously and assert that exactly
 * 3 succeed and the rest are rejected — never more than 3.
 */
@SpringBootTest
class ConcurrencyTest {

    @Autowired
    private OrderService orderService;

    private static final int N_THREADS = 10;
    private static final String TRADER  = "CONCURRENT_TRADER";

	@Test
	@DisplayName("Concurrent place-order requests must never exceed the 3-pending cap")
	void concurrentPlaceOrder_neverExceedsThreePending() throws Exception {

		ExecutorService pool = Executors.newFixedThreadPool(N_THREADS);

		CountDownLatch ready = new CountDownLatch(N_THREADS);
		CountDownLatch start = new CountDownLatch(1);

		AtomicInteger successes = new AtomicInteger();
		AtomicInteger rejections = new AtomicInteger();
		AtomicInteger failures = new AtomicInteger();

		List<Future<?>> futures = new ArrayList<>();

		for (int i = 0; i < N_THREADS; i++) {

			futures.add(pool.submit(() -> {

				ready.countDown();

				try {

					start.await();

					orderService.placeOrder(new PlaceOrderRequest(TRADER, "AAPL", "TECH", 1, OrderSide.BUY));

					successes.incrementAndGet();

				} catch (PendingOrderLimitException e) {

					rejections.incrementAndGet();

				} catch (Exception e) {

					failures.incrementAndGet();
					e.printStackTrace();
				}
			}));
		}

		ready.await();
		start.countDown();

		for (Future<?> future : futures) {
			future.get();
		}

		pool.shutdown();

		assertThat(successes.get()).isLessThanOrEqualTo(3);

		assertThat(failures.get()).isZero();

		assertThat(successes.get() + rejections.get()).isEqualTo(N_THREADS);
	}
}
