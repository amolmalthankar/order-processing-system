package com.assignment.orderprocessing.service;

import com.assignment.orderprocessing.dto.CreateOrderRequest;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Primary
public class ValidationChain implements OrderValidator {
    private final List<OrderValidator> validators;

    public ValidationChain(List<OrderValidator> validators) {
        this.validators = validators;
    }

    @Override
    public void validate(CreateOrderRequest request) {
        for (OrderValidator validator : validators) {
            // Skip itself to avoid infinite recursion
            if (validator instanceof ValidationChain) continue;
            validator.validate(request);
        }
    }
}
