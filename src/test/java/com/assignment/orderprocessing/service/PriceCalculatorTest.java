package com.assignment.orderprocessing.service;

import com.assignment.orderprocessing.dto.CreateOrderItemRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PriceCalculatorTest {

    private final PriceCalculator priceCalculator = new PriceCalculator();

    @Test
    void scalePrice_roundsCorrectly() {
        assertEquals(new BigDecimal("10.56"), priceCalculator.scalePrice(new BigDecimal("10.555")));
        assertEquals(new BigDecimal("10.55"), priceCalculator.scalePrice(new BigDecimal("10.554")));
        assertEquals(new BigDecimal("0.00"), priceCalculator.scalePrice(null));
    }

    @Test
    void calculateItemSubtotal_roundsCorrectly() {
        CreateOrderItemRequest item = new CreateOrderItemRequest("p1", 2, new BigDecimal("10.555"));
        assertEquals(new BigDecimal("21.11"), priceCalculator.calculateItemSubtotal(item));
    }

    @Test
    void calculateTotal_sumsCorrectly() {
        List<CreateOrderItemRequest> items = List.of(
                new CreateOrderItemRequest("p1", 1, new BigDecimal("10.00")),
                new CreateOrderItemRequest("p2", 2, new BigDecimal("5.00"))
        );
        assertEquals(new BigDecimal("20.00"), priceCalculator.calculateTotal(items));
    }
}
