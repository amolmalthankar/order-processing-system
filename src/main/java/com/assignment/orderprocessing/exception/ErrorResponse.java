package com.assignment.orderprocessing.exception;

import java.time.Instant;

public record ErrorResponse(
        String error,
        String code,
        Instant timestamp,
        String path
) {}
