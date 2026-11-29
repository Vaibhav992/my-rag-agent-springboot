package com.airesearch.config;

import com.airesearch.config.PlatformSettings.TopicProperties;
import com.airesearch.dto.event.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import tools.jackson.core.JacksonException;

@Configuration(proxyBeanMethods = false)
public class KafkaConfig {

    private static final int MAX_RETRIES = 4;
    private static final long INITIAL_BACKOFF_MILLIS = 500;
    private static final double BACKOFF_MULTIPLIER = 3;

    @Bean
    NewTopic notificationsTopic(TopicProperties properties) {
        return topic(Topics.NOTIFICATIONS, properties);
    }

    @Bean
    NewTopic ingestionTopic(TopicProperties properties) {
        return topic(Topics.DOCUMENT_INGESTION, properties);
    }

    @Bean
    NewTopic documentCleanupTopic(TopicProperties properties) {
        return topic(Topics.DOCUMENT_CLEANUP, properties);
    }

    @Bean
    NewTopic agentRunTopic(TopicProperties properties) {
        return topic(Topics.AGENT_RUNS, properties);
    }

    @Bean
    NewTopic deadLetterTopic(TopicProperties properties) {
        return topic(Topics.DEAD_LETTER, properties);
    }

    @Bean
    CommonErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate) {
        var recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate, (record, exception) -> new TopicPartition(Topics.DEAD_LETTER, -1));
        var backOff = new ExponentialBackOffWithMaxRetries(MAX_RETRIES);
        backOff.setInitialInterval(INITIAL_BACKOFF_MILLIS);
        backOff.setMultiplier(BACKOFF_MULTIPLIER);
        var errorHandler = new DefaultErrorHandler(recoverer, backOff);
        errorHandler.addNotRetryableExceptions(JacksonException.class);
        return errorHandler;
    }

    private NewTopic topic(String name, TopicProperties properties) {
        return TopicBuilder.name(name)
                .partitions(properties.partitions())
                .replicas(properties.replicas())
                .build();
    }
}
