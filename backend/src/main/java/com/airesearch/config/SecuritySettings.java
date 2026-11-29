package com.airesearch.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

public final class SecuritySettings {

    private SecuritySettings() {}

    @Validated
    @ConfigurationProperties("app.security")
    public record SecurityProperties(

            @NotBlank String jwtSecret,

            @NotNull Duration accessTokenTtl,

            @NotNull Duration refreshTokenTtl,

            boolean secureCookies,

            @Min(1) int maxFailedLogins,

            @NotNull Duration lockDuration,

            List<String> adminEmails,

            String adminPassword) {

        public SecurityProperties {
            adminEmails = adminEmails == null ? List.of() : List.copyOf(adminEmails);
        }

        @Override
        public String toString() {
            return "SecurityProperties[adminEmails=" + adminEmails.size() + "]";
        }

        public boolean isAdminEmail(String email) {
            return adminEmails.stream()
                    .anyMatch(admin -> admin.strip().equalsIgnoreCase(email));
        }
    }

    @ConfigurationProperties("app.oauth")
    public record OAuthProperties(Client google, Client github) {

        public record Client(String clientId, String clientSecret) {

            public boolean isConfigured() {
                return StringUtils.hasText(clientId) && StringUtils.hasText(clientSecret);
            }
        }
    }

    @Validated
    @ConfigurationProperties("app.encryption")
    public record EncryptionProperties(
            @NotBlank String masterKey,

            @Min(1) int keyVersion,

            List<String> previousKeys) {

        public EncryptionProperties {
            previousKeys = previousKeys == null ? List.of() : List.copyOf(previousKeys);
        }

        @Override
        public String toString() {
            return "EncryptionProperties[keyVersion=" + keyVersion + "]";
        }
    }

    @Validated
    @ConfigurationProperties("app.rate-limit")
    public record RateLimitProperties(

            @Min(1) int authRequests,

            @NotNull Duration authPeriod) {}
}
