package com.assignment.orderprocessing.service;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

@Component
public class OrderScheduler {
    private static final Logger LOGGER = LoggerFactory.getLogger(OrderScheduler.class);
    private final OrderService orderService;
    private final Clock clock;

    @Value("${app.scheduler.idempotency-cleanup.retention-days:1}")
    private int idempotencyRetentionDays;

    public OrderScheduler(OrderService orderService, Clock clock) {
        this.orderService = orderService;
        this.clock = clock;
    }

    @Scheduled(fixedRateString = "${app.scheduler.pending-to-processing.rate-ms:300000}")
    @SchedulerLock(name = "movePendingOrdersToProcessing", lockAtLeastFor = "PT1M", lockAtMostFor = "PT4M")
    public void movePendingOrdersToProcessing() {
        long started = System.currentTimeMillis();
        int updated = orderService.movePendingToProcessing();
        long duration = System.currentTimeMillis() - started;
        LOGGER.info("Scheduler run completed: movePendingToProcessing, updatedCount={}, durationMs={}", updated, duration);
    }

    @Scheduled(cron = "0 0 * * * *") // Every hour
    @SchedulerLock(name = "cleanupIdempotencyRecords", lockAtLeastFor = "PT5M", lockAtMostFor = "PT10M")
    public void cleanupIdempotencyRecords() {
        LOGGER.info("Starting idempotency record cleanup");
        orderService.cleanupOldIdempotencyRecords(clock.instant().minus(Duration.ofDays(idempotencyRetentionDays)));
        LOGGER.info("Idempotency record cleanup completed");
    }
}
