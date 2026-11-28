package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.airesearch.dto.ChangeStatusRequest;
import com.airesearch.dto.LoginRequest;
import com.airesearch.entity.UserStatus;
import com.airesearch.service.RateLimitService;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;

class AdminAndAuditIT extends IntegrationTest {

    @Autowired
    private RateLimitService rateLimitService;

    @Test
    void keepsOrdinaryUsersOutOfAdministration() {
        String email = uniqueEmail();
        registerAndVerify(email);
        Session user = signIn(email);

        client.get().uri("/api/v1/admin/audit-logs").exchange().expectStatus().isUnauthorized();
        client.get()
                .uri("/api/v1/admin/audit-logs")
                .headers(headers -> headers.setBearerAuth(user.accessToken()))
                .exchange()
                .expectStatus()
                .isForbidden();
    }

    @Test
    void letsAnAdministratorReadTheAuditLogAndDisableAUser() {
        registerAndVerify("admin@example.test");
        Session admin = signIn("admin@example.test");
        String email = uniqueEmail();
        registerAndVerify(email);
        Session user = signIn(email);

        client.patch()
                .uri("/api/v1/admin/users/{id}/status", user.userId())
                .headers(headers -> headers.setBearerAuth(admin.accessToken()))
                .body(new ChangeStatusRequest(UserStatus.DISABLED))
                .exchange()
                .expectStatus()
                .isOk();

        client.post()
                .uri("/api/v1/auth/refresh")
                .header(HttpHeaders.COOKIE, user.refreshCookie())
                .exchange()
                .expectStatus()
                .isUnauthorized();
        post("/api/v1/auth/login", new LoginRequest(email, PASSWORD))
                .expectStatus()
                .isForbidden();
        client.get()
                .uri("/api/v1/admin/audit-logs?action=USER_STATUS_CHANGED&actorId={id}", admin.userId())
                .headers(headers -> headers.setBearerAuth(admin.accessToken()))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.items[0].targetId")
                .isEqualTo(user.userId().toString())
                .jsonPath("$.items[0].details.status")
                .isEqualTo("DISABLED");
    }

    @Test
    void letsOnlyAnAdministratorRewrapApiKeys() {
        String email = uniqueEmail();
        registerAndVerify(email);
        Session user = signIn(email);

        client.post()
                .uri("/api/v1/admin/api-keys/rewrap")
                .headers(headers -> headers.setBearerAuth(user.accessToken()))
                .exchange()
                .expectStatus()
                .isForbidden();
    }

    @Test
    void refusesToChangeOrRemoveAuditEntries() {
        register(uniqueEmail());

        assertThatThrownBy(() -> jdbcClient.sql("UPDATE audit_log SET ip_address = 'x'").update())
                .hasMessageContaining("append-only");
        assertThatThrownBy(() -> jdbcClient.sql("DELETE FROM audit_log").update())
                .hasMessageContaining("append-only");
    }

    @Test
    void limitsRequestsOnceTheBucketIsEmpty() {
        String key = UUID.randomUUID().toString();
        Duration period = Duration.ofMinutes(1);

        assertThat(rateLimitService.tryConsume(key, 2, period)).isEmpty();
        assertThat(rateLimitService.tryConsume(key, 2, period)).isEmpty();
        assertThat(rateLimitService.tryConsume(key, 2, period)).isPresent();
    }
}
