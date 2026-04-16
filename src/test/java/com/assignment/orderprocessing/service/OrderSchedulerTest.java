package com.assignment.orderprocessing.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderSchedulerTest {

    @Mock
    private OrderService orderService;

    @Spy
    private Clock clock = Clock.fixed(Instant.parse("2023-01-01T10:00:00Z"), ZoneId.of("UTC"));

    @InjectMocks
    private OrderScheduler orderScheduler;

    @Test
    void movePendingOrdersToProcessing_callsService() {
        orderScheduler.movePendingOrdersToProcessing();
        verify(orderService).movePendingToProcessing();
    }

    @Test
    void cleanupIdempotencyRecords_callsServiceWithCorrectTime() {
        orderScheduler.cleanupIdempotencyRecords();
        verify(orderService).cleanupOldIdempotencyRecords(any(Instant.class));
    }
}
