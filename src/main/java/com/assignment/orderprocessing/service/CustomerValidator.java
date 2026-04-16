package com.assignment.orderprocessing.service;

import com.assignment.orderprocessing.dto.CreateOrderRequest;
import com.assignment.orderprocessing.exception.ApiException;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class CustomerValidator implements OrderValidator {
    @Override
    public void validate(CreateOrderRequest request) {
        if (request == null) {
            throw new ApiException("request body is required", "VALIDATION_ERROR", 400);
        }
        if (request.customerId() == null || request.customerId().trim().isEmpty()) {
            throw new ApiException("customerId must be non-blank", "VALIDATION_ERROR", 400);
        }
    }
}
