package com.assignment.orderprocessing.dto;

import com.assignment.orderprocessing.model.OrderStatus;

public enum OrderStatusFilter {
    ALL,
    PENDING,
    PROCESSING,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    public OrderStatus toOrderStatusOrNull() {
        if (this == ALL) {
            return null;
        }
        return OrderStatus.valueOf(this.name());
    }
}

