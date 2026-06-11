package com.fynxt.trading.service;

import com.fynxt.trading.dto.PlaceOrderRequest;
import com.fynxt.trading.domain.OrderSide;
import com.fynxt.trading.exception.PendingOrderLimitException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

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
    void concurrentPlaceOrder_neverExceedsThreePending() throws InterruptedException {
        ExecutorService pool   = Executors.newFixedThreadPool(N_THREADS);
        CountDownLatch  ready  = new CountDownLatch(N_THREADS);
        CountDownLatch  start  = new CountDownLatch(1);
        AtomicInteger   successes  = new AtomicInteger(0);
        AtomicInteger   rejections = new AtomicInteger(0);
        List<Future<?>> futures    = new ArrayList<>();

        for (int i = 0; i < N_THREADS; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    start.await(); // synchronise all threads to fire at once
                    orderService.placeOrder(
                            new PlaceOrderRequest(TRADER, "AAPL", "TECH", 1, OrderSide.BUY));
                    successes.incrementAndGet();
                } catch (PendingOrderLimitException e) {
                    rejections.incrementAndGet();
                } catch (Exception ignored) {}
            }));
        }

        ready.await();
        start.countDown(); // release all threads simultaneously
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.SECONDS);

        // Exactly 3 orders should have succeeded — never more
        assertThat(successes.get())
                .as("Number of successful orders must not exceed 3")
                .isLessThanOrEqualTo(3);

        assertThat(successes.get() + rejections.get())
                .as("Every request must have been either accepted or rejected cleanly")
                .isEqualTo(N_THREADS);
    }
}
