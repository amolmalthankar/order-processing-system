package com.assignment.orderprocessing.config;

import java.math.RoundingMode;

public final class OrderConstants {
    private OrderConstants() {}

    public static final int MONEY_SCALE = 2;
    public static final RoundingMode MONEY_ROUNDING = RoundingMode.HALF_UP;

    public static final int MAX_ITEMS_PER_ORDER = 100;
    public static final int MAX_QUANTITY_PER_ITEM = 100_000;
    public static final int IDEMPOTENCY_KEY_MAX_LENGTH = 256;
    
    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    
    public static final int DEFAULT_PAGE_LIMIT = 10;
    public static final int MAX_PAGE_LIMIT = 100;

    // Kafka topic names
    public static final String TOPIC_ORDER_CREATED = "order.created";
    public static final String TOPIC_ORDER_STATUS_CHANGED = "order.status-changed";
}
