package com.assignment.orderprocessing.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DtoCoverageTest {

    @Test
    void testSchedulerRunResponse() {
        SchedulerRunResponse response = new SchedulerRunResponse(5);
        assertEquals(5, response.updatedCount());
    }
    
    @Test
    void testUpdateOrderStatusRequest() {
        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest(com.assignment.orderprocessing.model.OrderStatus.SHIPPED);
        assertEquals(com.assignment.orderprocessing.model.OrderStatus.SHIPPED, request.status());
    }
}
