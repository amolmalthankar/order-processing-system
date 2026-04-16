package com.assignment.orderprocessing.service;

import com.assignment.orderprocessing.dto.CreateOrderItemRequest;
import com.assignment.orderprocessing.dto.CreateOrderRequest;
import com.assignment.orderprocessing.exception.ApiException;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@Order(3)
public class PricingValidator implements OrderValidator {
    @Override
    public void validate(CreateOrderRequest request) {
        for (CreateOrderItemRequest itemRequest : request.items()) {
            if (itemRequest.unitPrice() == null || itemRequest.unitPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ApiException("unitPrice must be > 0", "VALIDATION_ERROR", 400);
            }
        }
    }
}
