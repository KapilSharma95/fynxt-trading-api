package com.fynxt.trading.repository;

import com.fynxt.trading.domain.Order;
import com.fynxt.trading.domain.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * Count PENDING orders for a trader.
     *
     * Uses PESSIMISTIC_WRITE so that concurrent place-order requests for the
     * same trader serialize at the DB level — preventing a race where two
     * threads both read count=2 and both proceed to insert a 3rd order,
     * exceeding the 3-pending cap.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT COUNT(o) FROM Order o WHERE o.traderId = :traderId AND o.status = 'PENDING'")
    long countPendingByTraderIdForUpdate(@Param("traderId") String traderId);
    
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT o
			FROM Order o
			WHERE o.traderId = :traderId
			AND o.status = 'PENDING'
			""")
	List<Order> findPendingOrdersForUpdate(String traderId);

    List<Order> findByTraderId(String traderId);

    @Query("SELECT o FROM Order o WHERE o.traderId = :traderId AND o.status = :status")
    List<Order> findByTraderIdAndStatus(
            @Param("traderId") String traderId,
            @Param("status")   OrderStatus status
    );
}
