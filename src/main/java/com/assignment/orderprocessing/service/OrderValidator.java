package com.assignment.orderprocessing.service;

import com.assignment.orderprocessing.dto.CreateOrderRequest;

/**
 * Interface for the Chain of Responsibility pattern for order validation.
 */
public interface OrderValidator {
    void validate(CreateOrderRequest request);
}
