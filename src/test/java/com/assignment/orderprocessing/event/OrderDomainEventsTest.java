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

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

        orderService.updateStatus(order.getId(), com.assignment.orderprocessing.model.OrderStatus.PROCESSING);
        assertEquals(1, testEventListener.getChangedCount());
    }

    @Component
    public static class TestEventListener {
        private final AtomicInteger createdCount = new AtomicInteger(0);
        private final AtomicInteger changedCount = new AtomicInteger(0);

        @EventListener
        public void handleCreated(OrderCreatedEvent event) {
            createdCount.incrementAndGet();
        }

        @EventListener
        public void handleChanged(OrderStatusChangedEvent event) {
            changedCount.incrementAndGet();
        }

        public int getCreatedCount() { return createdCount.get(); }
        public int getChangedCount() { return changedCount.get(); }
        public void reset() {
            createdCount.set(0);
            changedCount.set(0);
        }
    }
}
