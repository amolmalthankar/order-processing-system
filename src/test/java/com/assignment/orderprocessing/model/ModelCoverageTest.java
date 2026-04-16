package com.assignment.orderprocessing.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModelCoverageTest {

    @Test
    void testOrderAccessors() {
        Order order = new Order();
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        order.setId(id);
        order.setCustomerId("c1");
        order.setStatus(OrderStatus.PENDING);
        order.setTotalAmount(BigDecimal.TEN);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        order.setVersion(1L);
        order.setItems(new java.util.ArrayList<>());

        assertEquals(id, order.getId());
        assertEquals("c1", order.getCustomerId());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertEquals(BigDecimal.TEN, order.getTotalAmount());
        assertEquals(now, order.getCreatedAt());
        assertEquals(now, order.getUpdatedAt());
        assertEquals(1L, order.getVersion());
        assertEquals(0, order.getItems().size());
    }

    @Test
    void testOrderItemAccessors() {
        OrderItem item = new OrderItem();
        UUID id = UUID.randomUUID();
        Order order = new Order();
        item.setId(id);
        item.setOrder(order);
        item.setProductId("p1");
        item.setQuantity(5);
        item.setUnitPrice(BigDecimal.ONE);
        item.setSubtotal(BigDecimal.TEN);

        assertEquals(id, item.getId());
        assertEquals(order, item.getOrder());
        assertEquals("p1", item.getProductId());
        assertEquals(5, item.getQuantity());
        assertEquals(BigDecimal.ONE, item.getUnitPrice());
        assertEquals(BigDecimal.TEN, item.getSubtotal());
    }
}
