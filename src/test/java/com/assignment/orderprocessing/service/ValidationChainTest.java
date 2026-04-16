package com.assignment.orderprocessing.service;

import com.assignment.orderprocessing.dto.CreateOrderRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ValidationChainTest {

    @Test
    void callsAllValidators() {
        OrderValidator v1 = mock(OrderValidator.class);
        OrderValidator v2 = mock(OrderValidator.class);
        ValidationChain chain = new ValidationChain(List.of(v1, v2));

        CreateOrderRequest request = new CreateOrderRequest("c1", List.of());
        chain.validate(request);

        verify(v1).validate(request);
        verify(v2).validate(request);
    }
}
