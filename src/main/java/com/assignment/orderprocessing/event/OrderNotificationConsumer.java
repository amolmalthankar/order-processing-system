package com.assignment.orderprocessing.event;

import com.assignment.orderprocessing.config.OrderConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Simulates a downstream notification service consuming order events.
 *
 * In a real microservices setup this would be a separate service (e.g. email-service,
 * push-notification-service). Here it runs in the same process to demonstrate the
 * full Kafka round-trip during a demo without extra infrastructure.
 *
 * Consumer group {@code notification-service} means:
 * - Each message is delivered to exactly one instance of this group.
 * - A second group (e.g. analytics-service) could independently consume the same topics.
 *
 * {@code @ConditionalOnProperty} keeps this bean absent in tests.
 */
@Component
@ConditionalOnProperty("spring.kafka.bootstrap-servers")
public class OrderNotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderNotificationConsumer.class);

    @KafkaListener(
            topics = OrderConstants.TOPIC_ORDER_CREATED,
            groupId = "notification-service",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleOrderCreated(OrderCreatedMessage message) {
        log.info("[NOTIFICATION] New order received — orderId={}, customerId={}, total={}",
                message.orderId(), message.customerId(), message.totalAmount());
        // In production: trigger welcome email / push notification
    }

    @KafkaListener(
            topics = OrderConstants.TOPIC_ORDER_STATUS_CHANGED,
            groupId = "notification-service",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleStatusChanged(OrderStatusChangedMessage message) {
        log.info("[NOTIFICATION] Order status changed — orderId={}, {} → {}",
                message.orderId(), message.previousStatus(), message.newStatus());
        // In production: send "your order is on its way" email, etc.
    }
}
