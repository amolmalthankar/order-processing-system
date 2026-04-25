package com.assignment.orderprocessing.event;

import com.assignment.orderprocessing.model.Order;
import com.assignment.orderprocessing.model.OrderStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Unit tests for Kafka message record factories.
 * Verifies that Order entity fields are correctly mapped to message payloads
 * without any JPA or Spring context.
 */
class KafkaMessageRecordTest {

    private Order buildOrder() {
        Order order = new Order();
        order.setId(UUID.fromString("11111111-1111-1111-1111-111111111111"));
        order.setCustomerId("cust-kafka");
        order.setStatus(OrderStatus.PENDING);
        order.setTotalAmount(new BigDecimal("199.99"));
        order.setCreatedAt(Instant.parse("2026-01-01T10:00:00Z"));
        order.setUpdatedAt(Instant.parse("2026-01-01T10:01:00Z"));
        return order;
    }

    // ── OrderCreatedMessage ───────────────────────────────────────────────────

    @Test
    void orderCreatedMessage_from_mapsAllFields() {
        Order order = buildOrder();
        OrderCreatedMessage msg = OrderCreatedMessage.from(order);

        assertEquals(order.getId(), msg.orderId());
        assertEquals("cust-kafka", msg.customerId());
        assertEquals(new BigDecimal("199.99"), msg.totalAmount());
        assertEquals("PENDING", msg.status());
        assertEquals(Instant.parse("2026-01-01T10:00:00Z"), msg.createdAt());
    }

    @Test
    void orderCreatedMessage_isRecord_equalsAndHashCode() {
        Order order = buildOrder();
        OrderCreatedMessage msg1 = OrderCreatedMessage.from(order);
        OrderCreatedMessage msg2 = OrderCreatedMessage.from(order);

        assertEquals(msg1, msg2);
        assertEquals(msg1.hashCode(), msg2.hashCode());
    }

    @Test
    void orderCreatedMessage_toString_containsOrderId() {
        Order order = buildOrder();
        OrderCreatedMessage msg = OrderCreatedMessage.from(order);
        assertNotNull(msg.toString());
        // Record toString includes field values — orderId should appear
        org.junit.jupiter.api.Assertions.assertTrue(msg.toString().contains("11111111-1111-1111-1111-111111111111"));
    }

    // ── OrderStatusChangedMessage ─────────────────────────────────────────────

    @Test
    void orderStatusChangedMessage_from_mapsAllFields() {
        Order order = buildOrder();
        order.setStatus(OrderStatus.PROCESSING);

        OrderStatusChangedMessage msg = OrderStatusChangedMessage.from(order, OrderStatus.PENDING);

        assertEquals(order.getId(), msg.orderId());
        assertEquals("cust-kafka", msg.customerId());
        assertEquals("PENDING", msg.previousStatus());
        assertEquals("PROCESSING", msg.newStatus());
        assertEquals(Instant.parse("2026-01-01T10:01:00Z"), msg.updatedAt());
    }

    @Test
    void orderStatusChangedMessage_differentTransitions() {
        Order order = buildOrder();

        order.setStatus(OrderStatus.SHIPPED);
        OrderStatusChangedMessage msg1 = OrderStatusChangedMessage.from(order, OrderStatus.PROCESSING);
        assertEquals("PROCESSING", msg1.previousStatus());
        assertEquals("SHIPPED", msg1.newStatus());

        order.setStatus(OrderStatus.DELIVERED);
        OrderStatusChangedMessage msg2 = OrderStatusChangedMessage.from(order, OrderStatus.SHIPPED);
        assertEquals("SHIPPED", msg2.previousStatus());
        assertEquals("DELIVERED", msg2.newStatus());

        order.setStatus(OrderStatus.CANCELLED);
        OrderStatusChangedMessage msg3 = OrderStatusChangedMessage.from(order, OrderStatus.PENDING);
        assertEquals("PENDING", msg3.previousStatus());
        assertEquals("CANCELLED", msg3.newStatus());
    }

    @Test
    void orderStatusChangedMessage_isRecord_equalsAndHashCode() {
        Order order = buildOrder();
        order.setStatus(OrderStatus.PROCESSING);

        OrderStatusChangedMessage msg1 = OrderStatusChangedMessage.from(order, OrderStatus.PENDING);
        OrderStatusChangedMessage msg2 = OrderStatusChangedMessage.from(order, OrderStatus.PENDING);

        assertEquals(msg1, msg2);
        assertEquals(msg1.hashCode(), msg2.hashCode());
    }
}
