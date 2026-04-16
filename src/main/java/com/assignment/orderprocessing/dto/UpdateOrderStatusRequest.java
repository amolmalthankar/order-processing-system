package com.assignment.orderprocessing.dto;

import com.assignment.orderprocessing.model.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(@NotNull OrderStatus status) {}
