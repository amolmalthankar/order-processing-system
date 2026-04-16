package com.assignment.orderprocessing.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IdempotencyRecordTest {

    @Test
    void testAccessors() {
        UUID orderId = UUID.randomUUID();
        Instant now = Instant.now();
        IdempotencyRecord record = new IdempotencyRecord("key", orderId, now);

        assertEquals("key", record.getKey());
        assertEquals(orderId, record.getOrderId());
    }
}
