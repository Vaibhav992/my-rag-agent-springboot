package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ApplicationIT extends IntegrationTest {

    @Test
    void appliesDatabaseExtensions() {
        var extensions = jdbcClient
                .sql("SELECT extname FROM pg_extension")
                .query(String.class)
                .list();

        assertThat(extensions).contains("vector", "citext");
    }

    @Test
    void reportsHealthy() {
        client.get()
                .uri("/actuator/health/readiness")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.status")
                .isEqualTo("UP");
    }

    @Test
    void requiresAuthenticationByDefault() {
        client.get()
                .uri("/api/v1/unknown")
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo("UNAUTHORIZED");
    }
}
