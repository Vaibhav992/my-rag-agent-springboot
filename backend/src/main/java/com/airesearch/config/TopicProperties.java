package com.airesearch.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.kafka")
public record TopicProperties(int partitions, short replicas) {}
