package com.airesearch.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.usage")
public record UsageLimitProperties(
        @Min(1) long userDailyTokens,

        @NotNull @Positive BigDecimal platformDailySpendUsd) {}
