package com.fynxt.trading.domain;

import jakarta.persistence.*;
import lombok.*;

/**
 * Represents the number of shares a trader holds for a particular stock.
 *
 * The (trader_id, stock) pair is unique — one row per stock per trader.
 * Quantity must be non-negative; the DB constraint enforces this as a
 * last line of defence alongside service-level checks.
 */
@Entity
@Table(
    name = "positions",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_positions_trader_stock",
        columnNames = {"trader_id", "stock"}
    ),
    indexes = {
        @Index(name = "idx_positions_trader_id", columnList = "trader_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Position {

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
}
