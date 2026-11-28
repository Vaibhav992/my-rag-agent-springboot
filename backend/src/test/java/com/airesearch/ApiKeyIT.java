package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;

import com.airesearch.dto.ApiKeyResponse;
import com.airesearch.dto.SaveApiKeyRequest;
import com.airesearch.entity.ApiProvider;
import com.airesearch.service.ApiKeyService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

class ApiKeyIT extends IntegrationTest {

    private static final String FIRST_KEY = "sk-first-0000000000000001";
    private static final String SECOND_KEY = "sk-second-000000000000002";

    @Autowired
    private ApiKeyService apiKeyService;

    @Test
    void showsOnlyTheLastFourCharacters() {
        Session user = newUser();

        save(user, ApiProvider.DEEPSEEK, FIRST_KEY)
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.lastFour")
                .isEqualTo("0001")
                .jsonPath("$.apiKey")
                .doesNotExist();

        assertThat(keysOf(user)).extracting(ApiKeyResponse::lastFour).containsExactly("0001");
    }

    @Test
    void storesNoReadableKeyInTheDatabaseOrTheAuditLog() {
        Session user = newUser();
        save(user, ApiProvider.DEEPSEEK, FIRST_KEY).expectStatus().isOk();

        long readableRows = jdbcClient
                .sql("""
                        SELECT count(*) FROM api_key_secret
                        WHERE encode(ciphertext, 'escape') LIKE :needle
                        """)
                .param("needle", "%sk-first%")
                .query(Long.class)
                .single();
        long leakedAuditEntries = jdbcClient
                .sql("SELECT count(*) FROM audit_log WHERE details::text LIKE :needle")
                .param("needle", "%sk-first%")
                .query(Long.class)
                .single();

        assertThat(readableRows).isZero();
        assertThat(leakedAuditEntries).isZero();
        assertThat(apiKeyService.reveal(user.userId(), ApiProvider.DEEPSEEK)).contains(FIRST_KEY);
    }

    @Test
    void replacesAnExistingKeyForTheSameProvider() {
        Session user = newUser();
        save(user, ApiProvider.COHERE, FIRST_KEY).expectStatus().isOk();

        save(user, ApiProvider.COHERE, SECOND_KEY).expectStatus().isOk();

        assertThat(keysOf(user)).hasSize(1);
        assertThat(apiKeyService.reveal(user.userId(), ApiProvider.COHERE)).contains(SECOND_KEY);
    }

    @Test
    void keepsEveryUsersKeysPrivate() {
        Session owner = newUser();
        Session stranger = newUser();
        save(owner, ApiProvider.DEEPSEEK, FIRST_KEY).expectStatus().isOk();

        delete(stranger, ApiProvider.DEEPSEEK).expectStatus().isNotFound();

        assertThat(keysOf(stranger)).isEmpty();
        assertThat(keysOf(owner)).hasSize(1);
    }

    @Test
    void deletesAKey() {
        Session user = newUser();
        save(user, ApiProvider.DEEPSEEK, FIRST_KEY).expectStatus().isOk();

        delete(user, ApiProvider.DEEPSEEK).expectStatus().isNoContent();

        assertThat(apiKeyService.reveal(user.userId(), ApiProvider.DEEPSEEK)).isEmpty();
    }

    @Test
    void rejectsMalformedKeysWithoutEchoingThem() {
        Session user = newUser();
        String malformed = "sk-has spaces " + UUID.randomUUID();

        String body = new String(save(user, ApiProvider.DEEPSEEK, malformed)
                .expectStatus()
                .isBadRequest()
                .expectBody()
                .returnResult()
                .getResponseBody());

        assertThat(body).contains("apiKey").doesNotContain(malformed);
    }

    private Session newUser() {
        String email = uniqueEmail();
        registerAndVerify(email);
        return signIn(email);
    }

    private RestTestClient.ResponseSpec save(Session user, ApiProvider provider, String key) {
        return client.put()
                .uri("/api/v1/api-keys/{provider}", provider)
                .headers(headers -> headers.setBearerAuth(user.accessToken()))
                .body(new SaveApiKeyRequest(key))
                .exchange();
    }

    private RestTestClient.ResponseSpec delete(Session user, ApiProvider provider) {
        return client.delete()
                .uri("/api/v1/api-keys/{provider}", provider)
                .headers(headers -> headers.setBearerAuth(user.accessToken()))
                .exchange();
    }

    private List<ApiKeyResponse> keysOf(Session user) {
        return client.get()
                .uri("/api/v1/api-keys")
                .headers(headers -> headers.setBearerAuth(user.accessToken()))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(new ParameterizedTypeReference<List<ApiKeyResponse>>() {})
                .returnResult()
                .getResponseBody();
    }
}
