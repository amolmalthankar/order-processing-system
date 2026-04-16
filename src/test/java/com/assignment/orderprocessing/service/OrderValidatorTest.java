package com.assignment.orderprocessing.service;

import com.assignment.orderprocessing.config.OrderConstants;
import com.assignment.orderprocessing.dto.CreateOrderItemRequest;
import com.assignment.orderprocessing.dto.CreateOrderRequest;
import com.assignment.orderprocessing.exception.ApiException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderValidatorTest {

    private final CustomerValidator customerValidator = new CustomerValidator();
    private final ItemsValidator itemsValidator = new ItemsValidator();
    private final PricingValidator pricingValidator = new PricingValidator();

    @Test
    void validateCreateRequest_success() {
        CreateOrderRequest request = new CreateOrderRequest("cust1", List.of(new CreateOrderItemRequest("p1", 1, BigDecimal.ONE)));
        assertDoesNotThrow(() -> customerValidator.validate(request));
        assertDoesNotThrow(() -> itemsValidator.validate(request));
    }

    @Test
    void validateCreateRequest_nullBody() {
        ApiException ex = assertThrows(ApiException.class, () -> customerValidator.validate(null));
        assertEquals("request body is required", ex.getMessage());
    }

    @Test
    void validateCreateRequest_blankCustomerId() {
        CreateOrderRequest request = new CreateOrderRequest("", List.of(new CreateOrderItemRequest("p1", 1, BigDecimal.ONE)));
        ApiException ex = assertThrows(ApiException.class, () -> customerValidator.validate(request));
        assertEquals("customerId must be non-blank", ex.getMessage());
    }

    @Test
    void validateCreateRequest_emptyItems() {
        CreateOrderRequest request = new CreateOrderRequest("cust1", List.of());
        ApiException ex = assertThrows(ApiException.class, () -> itemsValidator.validate(request));
        assertEquals("items must be non-empty", ex.getMessage());
    }

    @Test
    void validateCreateRequest_maxItemsExceeded() {
        List<CreateOrderItemRequest> items = new ArrayList<>();
        for (int i = 0; i <= OrderConstants.MAX_ITEMS_PER_ORDER; i++) {
            items.add(new CreateOrderItemRequest("p" + i, 1, BigDecimal.ONE));
        }
        CreateOrderRequest request = new CreateOrderRequest("cust1", items);
        ApiException ex = assertThrows(ApiException.class, () -> itemsValidator.validate(request));
        assertEquals("items size exceeds max limit", ex.getMessage());
    }

    @Test
    void validateItem_nullItem() {
        CreateOrderRequest request = new CreateOrderRequest("c1", new ArrayList<>() {{ add(null); }});
        ApiException ex = assertThrows(ApiException.class, () -> itemsValidator.validate(request));
        assertEquals("items contains null entry", ex.getMessage());
    }

    @Test
    void validateItem_blankProductId() {
        CreateOrderRequest request = new CreateOrderRequest("c1", List.of(new CreateOrderItemRequest(" ", 1, BigDecimal.TEN)));
        ApiException ex = assertThrows(ApiException.class, () -> itemsValidator.validate(request));
        assertEquals("productId must be non-blank", ex.getMessage());
    }

    @Test
    void validateItem_invalidQuantity() {
        CreateOrderRequest request = new CreateOrderRequest("c1", List.of(new CreateOrderItemRequest("p1", 0, BigDecimal.TEN)));
        ApiException ex = assertThrows(ApiException.class, () -> itemsValidator.validate(request));
        assertEquals("quantity must be >= 1", ex.getMessage());
    }

    @Test
    void validateItem_maxQuantityExceeded() {
        CreateOrderRequest request = new CreateOrderRequest("c1", List.of(new CreateOrderItemRequest("p1", OrderConstants.MAX_QUANTITY_PER_ITEM + 1, BigDecimal.TEN)));
        ApiException ex = assertThrows(ApiException.class, () -> itemsValidator.validate(request));
        assertEquals("quantity exceeds max limit", ex.getMessage());
    }

    @Test
    void validateItem_invalidPrice() {
        CreateOrderRequest request = new CreateOrderRequest("c1", List.of(new CreateOrderItemRequest("p1", 1, BigDecimal.ZERO)));
        ApiException ex = assertThrows(ApiException.class, () -> pricingValidator.validate(request));
        assertEquals("unitPrice must be > 0", ex.getMessage());
    }
}
