package com.assignment.orderprocessing;

import com.assignment.orderprocessing.dto.CreateOrderItemRequest;
import com.assignment.orderprocessing.dto.CreateOrderRequest;
import com.assignment.orderprocessing.exception.ApiException;
import com.assignment.orderprocessing.model.Order;
import com.assignment.orderprocessing.model.OrderStatus;
import com.assignment.orderprocessing.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class OrderServiceTest {

    @Autowired
    private OrderService orderService;

    @Test
    void computesTotalAmountAndStartsPending() {
        Order order = orderService.createOrder(new CreateOrderRequest(
                "cust-service",
                List.of(
                        new CreateOrderItemRequest("p1", 2, new BigDecimal("100.00")),
                        new CreateOrderItemRequest("p2", 1, new BigDecimal("50.00"))
                )
        ), null);

        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertEquals(new BigDecimal("250.00"), order.getTotalAmount());
    }

    @Test
    void rejectsInvalidTransition() {
        Order order = orderService.createOrder(new CreateOrderRequest(
                "cust-invalid",
                List.of(new CreateOrderItemRequest("p1", 1, new BigDecimal("10.00")))
        ), null);

        // PENDING -> SHIPPED is invalid.
        // Even if scheduler moves it to PROCESSING, PROCESSING -> DELIVERED is invalid.
        assertThrows(ApiException.class, () -> orderService.updateStatus(order.getId(), OrderStatus.DELIVERED));
    }
}
