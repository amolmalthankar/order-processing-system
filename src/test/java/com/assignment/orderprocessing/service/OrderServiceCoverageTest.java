package com.assignment.orderprocessing.service;

import com.assignment.orderprocessing.config.OrderConstants;
import com.assignment.orderprocessing.dto.CreateOrderItemRequest;
import com.assignment.orderprocessing.dto.CreateOrderRequest;
import com.assignment.orderprocessing.exception.ApiException;
import com.assignment.orderprocessing.model.Order;
import com.assignment.orderprocessing.model.OrderStatus;
import com.assignment.orderprocessing.repository.IdempotencyRecordRepository;
import com.assignment.orderprocessing.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class OrderServiceCoverageTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private IdempotencyRecordRepository idempotencyRecordRepository;

    @Test
    void idempotencyNormalization_failures() {
        CreateOrderRequest request = new CreateOrderRequest("c1", List.of(new CreateOrderItemRequest("p1", 1, BigDecimal.ONE)));
        
        assertThrows(ApiException.class, () -> orderService.createOrder(request, "  "));
        
        String longKey = "a".repeat(OrderConstants.IDEMPOTENCY_KEY_MAX_LENGTH + 1);
        assertThrows(ApiException.class, () -> orderService.createOrder(request, longKey));
    }

    @Test
    void itemAggregation_mergesSameProduct() {
        CreateOrderRequest request = new CreateOrderRequest("c1", List.of(
                new CreateOrderItemRequest("p1", 2, new BigDecimal("10.00")),
                new CreateOrderItemRequest("p1", 3, new BigDecimal("10.00"))
        ));
        
        Order order = orderService.createOrder(request, null);
        assertEquals(1, order.getItems().size());
        assertEquals(5, order.getItems().get(0).getQuantity());
        assertEquals(new BigDecimal("50.00"), order.getTotalAmount());
    }

    @Test
    void itemAggregation_rejectsDifferentPriceForSameProduct() {
        CreateOrderRequest request = new CreateOrderRequest("c1", List.of(
                new CreateOrderItemRequest("p1", 2, new BigDecimal("10.00")),
                new CreateOrderItemRequest("p1", 3, new BigDecimal("11.00"))
        ));
        
        assertThrows(ApiException.class, () -> orderService.createOrder(request, null));
    }

    @Test
    void listOrders_paginationAndFiltering() {
        orderService.listOrders(null, null); // Hits default limit
        orderService.listOrders(OrderStatus.PENDING, 5);
        orderService.listOrders(null, 2);
    }

    @Test
    void updateStatus_validation() {
        UUID id = UUID.randomUUID();
        assertThrows(ApiException.class, () -> orderService.updateStatus(id, null));
    }

    @Test
    void cancelOrder_failures() {
        Order order = orderService.createOrder(new CreateOrderRequest("c1", List.of(new CreateOrderItemRequest("p1", 1, BigDecimal.TEN))), null);
        orderService.updateStatus(order.getId(), OrderStatus.PROCESSING);
        
        assertThrows(ApiException.class, () -> orderService.cancelOrder(order.getId()));
    }

    @Test
    void cleanupIdempotencyRecords_runs() {
        assertDoesNotThrow(() -> orderService.cleanupOldIdempotencyRecords(Instant.now()));
    }
}
