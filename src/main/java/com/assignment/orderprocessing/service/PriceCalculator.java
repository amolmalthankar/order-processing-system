package com.assignment.orderprocessing.service;

import com.assignment.orderprocessing.config.OrderConstants;
import com.assignment.orderprocessing.dto.CreateOrderItemRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class PriceCalculator {

    public BigDecimal scalePrice(BigDecimal price) {
        if (price == null) return new BigDecimal("0.00");
        return price.setScale(OrderConstants.MONEY_SCALE, OrderConstants.MONEY_ROUNDING);
    }

    public BigDecimal calculateItemSubtotal(CreateOrderItemRequest item) {
        return item.unitPrice().multiply(BigDecimal.valueOf(item.quantity()))
                .setScale(OrderConstants.MONEY_SCALE, OrderConstants.MONEY_ROUNDING);
    }

    public BigDecimal calculateTotal(List<CreateOrderItemRequest> items) {
        return items.stream()
                .map(this::calculateItemSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(OrderConstants.MONEY_SCALE, OrderConstants.MONEY_ROUNDING);
    }
}
