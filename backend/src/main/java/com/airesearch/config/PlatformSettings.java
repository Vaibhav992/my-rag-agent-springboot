package com.airesearch.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

public final class PlatformSettings {

    private PlatformSettings() {}

    @Validated
    @ConfigurationProperties("app")
    public record AppProperties(
            @NotBlank String frontendUrl) {}

    @Validated
    @ConfigurationProperties("app.email")
    public record EmailProperties(Provider provider, @NotBlank String from, String resendApiKey) {

        public enum Provider {
            SMTP,
            RESEND
        }
    }

    @ConfigurationProperties("app.kafka")
    public record TopicProperties(int partitions, short replicas) {}
}
