package com.assignment.orderprocessing.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Declares Kafka topics. Spring auto-creates them on startup if they don't exist.
 * Only active when {@code spring.kafka.bootstrap-servers} is set (i.e., not in tests).
 */
@Configuration
@ConditionalOnProperty("spring.kafka.bootstrap-servers")
public class KafkaTopicConfig {

    @Bean
    public NewTopic orderCreatedTopic() {
        return TopicBuilder.name(OrderConstants.TOPIC_ORDER_CREATED)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic orderStatusChangedTopic() {
        return TopicBuilder.name(OrderConstants.TOPIC_ORDER_STATUS_CHANGED)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
