package com.assignment.orderprocessing.dto;

import com.assignment.orderprocessing.model.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        String customerId,
        OrderStatus status,
        BigDecimal totalAmount,
        Instant createdAt,
        Instant updatedAt,
        Long version,
        List<OrderItemResponse> items
) {}
