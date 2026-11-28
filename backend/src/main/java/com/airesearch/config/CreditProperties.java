package com.airesearch.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.credits")
public record CreditProperties(
        @Min(0) long signupGrant,

        @NotNull Duration reservationTtl) {}
