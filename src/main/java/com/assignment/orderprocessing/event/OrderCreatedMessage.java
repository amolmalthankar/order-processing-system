package com.assignment.orderprocessing.event;

import com.assignment.orderprocessing.model.Order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Kafka message payload published when a new order is created.
 * A plain record — no JPA entities, no lazy-loading surprises.
 */
public record OrderCreatedMessage(
        UUID orderId,
        String customerId,
        BigDecimal totalAmount,
        String status,
        Instant createdAt
) {
    public static OrderCreatedMessage from(Order order) {
        return new OrderCreatedMessage(
                order.getId(),
                order.getCustomerId(),
                order.getTotalAmount(),
                order.getStatus().name(),
                order.getCreatedAt()
        );
    }
}
