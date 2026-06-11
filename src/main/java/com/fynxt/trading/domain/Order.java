package com.fynxt.trading.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Represents a trader's buy or sell order.
 *
 * Optimistic locking (@Version) is used to prevent concurrent fill/cancel races:
 * if two threads attempt to update the same order simultaneously, one will fail
 * with an OptimisticLockException which we surface as a 409 Conflict.
 */
@Entity
@Table(
    name = "orders",
    indexes = {
        @Index(name = "idx_orders_trader_status", columnList = "trader_id, status"),
        @Index(name = "idx_orders_trader_id",     columnList = "trader_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trader_id", nullable = false, length = 50)
    private String traderId;

    @Column(nullable = false, length = 20)
    private String stock;

    @Column(nullable = false, length = 50)
    private String sector;

    @Column(nullable = false)
    private Integer quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private OrderSide side;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private OrderStatus status;

    /** Optimistic locking — prevents double-fill / double-cancel races. */
    @Version
    @Column(nullable = false)
    private Long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
