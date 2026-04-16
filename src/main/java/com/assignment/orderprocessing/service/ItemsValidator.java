package com.assignment.orderprocessing.service;

import com.assignment.orderprocessing.config.OrderConstants;
import com.assignment.orderprocessing.dto.CreateOrderItemRequest;
import com.assignment.orderprocessing.dto.CreateOrderRequest;
import com.assignment.orderprocessing.exception.ApiException;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class ItemsValidator implements OrderValidator {
    @Override
    public void validate(CreateOrderRequest request) {
        if (request.items() == null || request.items().isEmpty()) {
            throw new ApiException("items must be non-empty", "VALIDATION_ERROR", 400);
        }
        if (request.items().size() > OrderConstants.MAX_ITEMS_PER_ORDER) {
            throw new ApiException("items size exceeds max limit", "VALIDATION_ERROR", 400);
        }

        for (CreateOrderItemRequest itemRequest : request.items()) {
            validateItem(itemRequest);
        }
    }

    private void validateItem(CreateOrderItemRequest itemRequest) {
        if (itemRequest == null) {
            throw new ApiException("items contains null entry", "VALIDATION_ERROR", 400);
        }
        String productId = itemRequest.productId() == null ? null : itemRequest.productId().trim();
        if (productId == null || productId.isEmpty()) {
            throw new ApiException("productId must be non-blank", "VALIDATION_ERROR", 400);
        }

        Integer quantity = itemRequest.quantity();
        if (quantity == null || quantity < 1) {
            throw new ApiException("quantity must be >= 1", "VALIDATION_ERROR", 400);
        }
        if (quantity > OrderConstants.MAX_QUANTITY_PER_ITEM) {
            throw new ApiException("quantity exceeds max limit", "VALIDATION_ERROR", 400);
        }
    }
}
