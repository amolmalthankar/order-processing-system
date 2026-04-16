package com.assignment.orderprocessing.repository;

import com.assignment.orderprocessing.model.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, String> {
    void deleteByCreatedAtBefore(Instant instant);
}

