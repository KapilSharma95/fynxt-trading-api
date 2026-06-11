package com.fynxt.trading.repository;

import com.fynxt.trading.domain.Position;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PositionRepository extends JpaRepository<Position, Long> {

    List<Position> findByTraderId(String traderId);

    /**
     * Fetch a single position with a PESSIMISTIC_WRITE lock.
     *
     * Used when adjusting quantities during fill so that two concurrent fills
     * of the same stock for the same trader cannot both read the same stale
     * quantity and both proceed to decrement it.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Position p WHERE p.traderId = :traderId AND p.stock = :stock")
    Optional<Position> findByTraderIdAndStockForUpdate(
            @Param("traderId") String traderId,
            @Param("stock")    String stock
    );

    Optional<Position> findByTraderIdAndStock(String traderId, String stock);
}
