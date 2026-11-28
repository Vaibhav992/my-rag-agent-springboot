package com.airesearch.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.agent")
public record AgentProperties(
        @Min(1) int maxToolCalls,

        @Min(1000) long maxInputTokens,

        @Min(100) long maxOutputTokens,

        @NotNull Duration timeout) {}
