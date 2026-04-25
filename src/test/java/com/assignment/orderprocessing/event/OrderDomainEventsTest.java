package com.assignment.orderprocessing.event;

import com.assignment.orderprocessing.dto.CreateOrderItemRequest;
import com.assignment.orderprocessing.dto.CreateOrderRequest;
import com.assignment.orderprocessing.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.assignment.orderprocessing.model.Order;
import com.assignment.orderprocessing.model.OrderStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@Import(OrderDomainEventsTest.TestEventListener.class)
@TestPropertySource(properties = "spring.task.scheduling.enabled=false")
class OrderDomainEventsTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private TestEventListener testEventListener;

    @Test
    void publishesCreatedAndStatusChangedEvents() {
        testEventListener.reset();

        var order = orderService.createOrder(new CreateOrderRequest("c1", List.of(new CreateOrderItemRequest("p1", 1, BigDecimal.TEN))), null);
        assertEquals(1, testEventListener.getCreatedCount());

        orderService.updateStatus(order.getId(), OrderStatus.PROCESSING);
        assertEquals(1, testEventListener.getChangedCount());
    }

    @Test
    void orderCreatedEvent_getterReturnsOrder() {
        testEventListener.reset();

        orderService.createOrder(new CreateOrderRequest("getter-cust", List.of(new CreateOrderItemRequest("p1", 1, BigDecimal.TEN))), null);

        Order captured = testEventListener.getLastCreatedOrder();
        assertNotNull(captured);
        assertEquals("getter-cust", captured.getCustomerId());
        assertEquals(OrderStatus.PENDING, captured.getStatus());
    }

    @Test
    void orderStatusChangedEvent_gettersReturnOrderAndPreviousStatus() {
        testEventListener.reset();

        var order = orderService.createOrder(new CreateOrderRequest("sc-cust", List.of(new CreateOrderItemRequest("p1", 1, BigDecimal.TEN))), null);
        orderService.updateStatus(order.getId(), OrderStatus.PROCESSING);

        Order capturedOrder = testEventListener.getLastChangedOrder();
        OrderStatus capturedPrev = testEventListener.getLastPreviousStatus();

        assertNotNull(capturedOrder);
        assertEquals(OrderStatus.PROCESSING, capturedOrder.getStatus());
        assertEquals(OrderStatus.PENDING, capturedPrev);
    }

    @Component
    public static class TestEventListener {
        private final AtomicInteger createdCount = new AtomicInteger(0);
        private final AtomicInteger changedCount = new AtomicInteger(0);
        private final AtomicReference<Order> lastCreatedOrder = new AtomicReference<>();
        private final AtomicReference<Order> lastChangedOrder = new AtomicReference<>();
        private final AtomicReference<OrderStatus> lastPreviousStatus = new AtomicReference<>();

        @EventListener
        public void handleCreated(OrderCreatedEvent event) {
            createdCount.incrementAndGet();
            lastCreatedOrder.set(event.getOrder());
        }

        @EventListener
        public void handleChanged(OrderStatusChangedEvent event) {
            changedCount.incrementAndGet();
            lastChangedOrder.set(event.getOrder());
            lastPreviousStatus.set(event.getPreviousStatus());
        }

        public int getCreatedCount() { return createdCount.get(); }
        public int getChangedCount() { return changedCount.get(); }
        public Order getLastCreatedOrder() { return lastCreatedOrder.get(); }
        public Order getLastChangedOrder() { return lastChangedOrder.get(); }
        public OrderStatus getLastPreviousStatus() { return lastPreviousStatus.get(); }
        public void reset() {
            createdCount.set(0);
            changedCount.set(0);
            lastCreatedOrder.set(null);
            lastChangedOrder.set(null);
            lastPreviousStatus.set(null);
        }
    }
}
