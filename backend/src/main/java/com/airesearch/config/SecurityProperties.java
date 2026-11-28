package com.airesearch.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.security")
public record SecurityProperties(

        @NotBlank String jwtSecret,

        @NotNull Duration accessTokenTtl,

        @NotNull Duration refreshTokenTtl,

        boolean secureCookies,

        @Min(1) int maxFailedLogins,

        @NotNull Duration lockDuration,

        List<String> adminEmails) {

    public SecurityProperties {
        adminEmails = adminEmails == null ? List.of() : List.copyOf(adminEmails);
    }

    public boolean isAdminEmail(String email) {
        return adminEmails.stream()
                .anyMatch(admin -> admin.strip().equalsIgnoreCase(email));
    }
}
