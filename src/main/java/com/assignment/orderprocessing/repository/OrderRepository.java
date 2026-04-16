package com.assignment.orderprocessing.repository;

import com.assignment.orderprocessing.model.Order;
import com.assignment.orderprocessing.model.OrderStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    
    // We keep EntityGraph on findById because it doesn't use pagination
    @EntityGraph(attributePaths = "items")
    Optional<Order> findById(UUID id);

    // We REMOVE EntityGraph from paginated queries to prevent in-memory pagination (HHH90003004)
    List<Order> findByStatus(OrderStatus status, Pageable pageable);

    @Modifying
    @Query("""
        update Order o 
        set o.status = com.assignment.orderprocessing.model.OrderStatus.PROCESSING, 
            o.updatedAt = :updatedAt,
            o.version = o.version + 1
        where o.status = com.assignment.orderprocessing.model.OrderStatus.PENDING
        """)
    int movePendingToProcessing(@Param("updatedAt") Instant updatedAt);
}
