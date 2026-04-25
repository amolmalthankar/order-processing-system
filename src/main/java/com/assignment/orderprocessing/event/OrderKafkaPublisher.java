package com.assignment.orderprocessing.event;

import com.assignment.orderprocessing.config.OrderConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Bridges Spring domain events → Kafka topics.
 *
 * Design notes:
 * - OrderService publishes Spring ApplicationEvents (unchanged). This class listens
 *   to those events and forwards them to Kafka, keeping the service layer free of
 *   Kafka-specific code.
 * - {@code @Async} keeps Kafka I/O off the HTTP thread. Falls back gracefully on error.
 * - {@code @ConditionalOnProperty} ensures this bean is NOT created during tests
 *   (where spring.kafka.bootstrap-servers is absent), so no embedded Kafka needed.
 */
@Component
@ConditionalOnProperty("spring.kafka.bootstrap-servers")
public class OrderKafkaPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderKafkaPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public OrderKafkaPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Async
    @EventListener
    public void onOrderCreated(OrderCreatedEvent event) {
        OrderCreatedMessage message = OrderCreatedMessage.from(event.getOrder());
        kafkaTemplate.send(OrderConstants.TOPIC_ORDER_CREATED, message.orderId().toString(), message)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish order.created for orderId={}", message.orderId(), ex);
                    } else {
                        log.info("Published order.created for orderId={} to partition={}",
                                message.orderId(), result.getRecordMetadata().partition());
                    }
                });
    }

    @Async
    @EventListener
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        OrderStatusChangedMessage message = OrderStatusChangedMessage.from(event.getOrder(), event.getPreviousStatus());
        kafkaTemplate.send(OrderConstants.TOPIC_ORDER_STATUS_CHANGED, message.orderId().toString(), message)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish order.status-changed for orderId={}", message.orderId(), ex);
                    } else {
                        log.info("Published order.status-changed for orderId={} [{} → {}] to partition={}",
                                message.orderId(), message.previousStatus(), message.newStatus(),
                                result.getRecordMetadata().partition());
                    }
                });
    }
}
