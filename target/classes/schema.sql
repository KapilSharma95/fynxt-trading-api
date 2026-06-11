-- =============================================================================
-- FYNXT Trading API - MySQL 8.0 Schema
-- =============================================================================

CREATE TABLE IF NOT EXISTS orders (
id BIGINT NOT NULL AUTO_INCREMENT,
trader_id VARCHAR(50) NOT NULL,
stock VARCHAR(20) NOT NULL,
sector VARCHAR(50) NOT NULL,
quantity INT NOT NULL,
side ENUM('BUY','SELL') NOT NULL,
status ENUM('PENDING','FILLED','CANCELLED') NOT NULL DEFAULT 'PENDING',
version BIGINT NOT NULL DEFAULT 0,
created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
ON UPDATE CURRENT_TIMESTAMP,

```
PRIMARY KEY (id),

CONSTRAINT chk_order_qty
    CHECK (quantity > 0)
```

) ENGINE=InnoDB;

CREATE INDEX idx_orders_trader_status
ON orders(trader_id, status);

-- =============================================================================
-- Positions
-- =============================================================================

CREATE TABLE IF NOT EXISTS positions (
id BIGINT NOT NULL AUTO_INCREMENT,
trader_id VARCHAR(50) NOT NULL,
stock VARCHAR(20) NOT NULL,
sector VARCHAR(50) NOT NULL,
quantity INT NOT NULL DEFAULT 0,

```
PRIMARY KEY (id),

UNIQUE KEY uq_positions_trader_stock (trader_id, stock),

CONSTRAINT chk_position_qty
    CHECK (quantity >= 0)
```

) ENGINE=InnoDB;

CREATE INDEX idx_positions_trader_id
ON positions(trader_id);
