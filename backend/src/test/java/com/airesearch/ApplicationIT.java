package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;

import com.airesearch.common.web.RequestIdFilter;
import com.airesearch.system.web.SystemInfoResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
class ApplicationIT {

    @Autowired
    private RestTestClient client;

    @Autowired
    private JdbcClient jdbcClient;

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
    void describesTheRunningApplication() {
        var result = client.get()
                .uri("/api/v1/system/info")
                .exchange()
                .expectStatus()
                .isOk()
                .expectHeader()
                .exists(RequestIdFilter.HEADER)
                .expectBody(SystemInfoResponse.class)
                .returnResult();

        assertThat(result.getResponseBody()).satisfies(info -> {
            assertThat(info.name()).isEqualTo("AI Research Assistant");
            assertThat(info.version()).isNotBlank();
            assertThat(info.serverTime()).isNotNull();
        });
    }

    @Test
    void returnsProblemDetailsForUnknownRoutes() {
        client.get()
                .uri("/api/v1/unknown")
                .exchange()
                .expectStatus()
                .isNotFound()
                .expectBody()
                .jsonPath("$.status")
                .isEqualTo(404);
    }
}
