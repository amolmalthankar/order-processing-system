package com.assignment.orderprocessing.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "idempotency_records", indexes = {
        @jakarta.persistence.Index(name = "idx_idem_created_at", columnList = "created_at")
})
public class IdempotencyRecord {

    @Id
    @Column(name = "idempotency_key", nullable = false, length = 256)
    private String key;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected IdempotencyRecord() {}

    public IdempotencyRecord(String key, UUID orderId, Instant createdAt) {
        this.key = key;
        this.orderId = orderId;
        this.createdAt = createdAt;
    }

    public String getKey() {
        return key;
    }

    public UUID getOrderId() {
        return orderId;
    }
}

