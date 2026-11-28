package com.airesearch.config;

import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class LiveEventsConfig {

    public static final String CHANNEL = "live-events";
}
