package com.assignment.orderprocessing.event;

import com.assignment.orderprocessing.model.Order;
import com.assignment.orderprocessing.model.OrderStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Kafka message payload published whenever an order transitions to a new status.
 * A plain record — no JPA entities, no lazy-loading surprises.
 */
public record OrderStatusChangedMessage(
        UUID orderId,
        String customerId,
        String previousStatus,
        String newStatus,
        Instant updatedAt
) {
    public static OrderStatusChangedMessage from(Order order, OrderStatus previousStatus) {
        return new OrderStatusChangedMessage(
                order.getId(),
                order.getCustomerId(),
                previousStatus.name(),
                order.getStatus().name(),
                order.getUpdatedAt()
        );
    }
}
