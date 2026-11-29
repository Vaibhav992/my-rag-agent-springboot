package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;

import com.airesearch.dto.AuthDtos.ChangePasswordRequest;
import com.airesearch.dto.AuthDtos.EmailAddressRequest;
import com.airesearch.dto.AuthDtos.LoginRequest;
import com.airesearch.dto.AuthDtos.RegisterRequest;
import com.airesearch.dto.AuthDtos.ResetPasswordRequest;
import com.airesearch.dto.AuthDtos.TokenRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.client.RestTestClient;

class AuthFlowIT extends IntegrationTest {

    @Test
    void registersVerifiesSignsInAndReadsTheProfile() {
        String email = uniqueEmail();
        registerAndVerify(email);

        Session session = signIn(email);

        client.get()
                .uri("/api/v1/users/me")
                .headers(headers -> headers.setBearerAuth(session.accessToken()))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.email")
                .isEqualTo(email)
                .jsonPath("$.role")
                .isEqualTo("USER")
                .jsonPath("$.passwordHash")
                .doesNotExist();
    }

    @Test
    void tellsAPersonThatTheEmailIsAlreadyRegistered() {
        String email = uniqueEmail();
        registerAndVerify(email);

        post("/api/v1/auth/register", new RegisterRequest(email.toUpperCase(), PASSWORD, "Someone Else"))
                .expectStatus()
                .isEqualTo(409)
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo("EMAIL_ALREADY_REGISTERED");

        assertThat(jdbcClient
                .sql("SELECT count(*) FROM app_user WHERE email = CAST(:email AS citext)")
                .param("email", email)
                .query(Long.class)
                .single())
                .isOne();
    }

    @Test
    void refusesSignInUntilTheEmailIsVerified() {
        String email = uniqueEmail();
        register(email);

        post("/api/v1/auth/login", new LoginRequest(email, PASSWORD))
                .expectStatus()
                .isForbidden()
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo("EMAIL_NOT_VERIFIED");
    }

    @Test
    void acceptsAVerificationTokenOnlyOnce() {
        String email = uniqueEmail();
        register(email);
        var request = new TokenRequest(awaitToken(email, "Verify your email"));

        post("/api/v1/auth/verify-email", request).expectStatus().isNoContent();

        post("/api/v1/auth/verify-email", request).expectStatus().isBadRequest();
    }

    @Test
    void revokesTheWholeSessionFamilyWhenARefreshTokenIsReused() {
        String email = uniqueEmail();
        registerAndVerify(email);
        Session first = signIn(email);

        Session second = session(refresh(first.refreshCookie()));
        assertThat(second.refreshCookie()).isNotEqualTo(first.refreshCookie());

        refresh(first.refreshCookie()).expectStatus().isUnauthorized();
        refresh(second.refreshCookie()).expectStatus().isUnauthorized();
    }

    @Test
    void endsTheSessionOnLogout() {
        String email = uniqueEmail();
        registerAndVerify(email);
        Session session = signIn(email);

        client.post()
                .uri("/api/v1/auth/logout")
                .header(HttpHeaders.COOKIE, session.refreshCookie())
                .exchange()
                .expectStatus()
                .isNoContent();

        refresh(session.refreshCookie()).expectStatus().isUnauthorized();
    }

    @Test
    void locksTheAccountAfterRepeatedFailures() {
        String email = uniqueEmail();
        registerAndVerify(email);
        for (int attempt = 0; attempt < 5; attempt++) {
            post("/api/v1/auth/login", new LoginRequest(email, "wrong-password"))
                    .expectStatus()
                    .isUnauthorized();
        }

        post("/api/v1/auth/login", new LoginRequest(email, PASSWORD))
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void resetsThePasswordAndSignsOutExistingSessions() {
        String email = uniqueEmail();
        registerAndVerify(email);
        Session session = signIn(email);
        post("/api/v1/auth/forgot-password", new EmailAddressRequest(email))
                .expectStatus()
                .isAccepted();
        String token = awaitToken(email, "Reset your password");

        post("/api/v1/auth/reset-password", new ResetPasswordRequest(token, "a-brand-new-password"))
                .expectStatus()
                .isNoContent();

        refresh(session.refreshCookie()).expectStatus().isUnauthorized();
        post("/api/v1/auth/login", new LoginRequest(email, PASSWORD))
                .expectStatus()
                .isUnauthorized();
        post("/api/v1/auth/login", new LoginRequest(email, "a-brand-new-password"))
                .expectStatus()
                .isOk();
    }

    @Test
    void changesThePasswordOnlyWithTheCurrentOne() {
        String email = uniqueEmail();
        registerAndVerify(email);
        Session session = signIn(email);

        changePassword(session, "not-my-password").expectStatus().isEqualTo(422);
        changePassword(session, PASSWORD).expectStatus().isNoContent();

        refresh(session.refreshCookie()).expectStatus().isUnauthorized();
    }

    private RestTestClient.ResponseSpec changePassword(Session session, String currentPassword) {
        return client.post()
                .uri("/api/v1/auth/change-password")
                .headers(headers -> headers.setBearerAuth(session.accessToken()))
                .body(new ChangePasswordRequest(currentPassword, "another-long-password"))
                .exchange();
    }

    private RestTestClient.ResponseSpec refresh(String cookie) {
        return client.post()
                .uri("/api/v1/auth/refresh")
                .header(HttpHeaders.COOKIE, cookie)
                .exchange();
    }
}
