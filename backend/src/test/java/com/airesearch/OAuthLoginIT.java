package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.airesearch.dto.AuthDtos.LoginRequest;
import com.airesearch.dto.AuthDtos.OAuthProfile;
import com.airesearch.entity.UserIdentity.IdentityProvider;
import com.airesearch.exception.ApplicationException;
import com.airesearch.service.OAuthLoginService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

class OAuthLoginIT extends IntegrationTest {

    @Autowired
    private OAuthLoginService oauthLoginService;

    @LocalServerPort
    private int port;

    @Test
    void createsAVerifiedUserOnFirstSignInAndReusesItLater() {
        var profile = profile(uniqueEmail(), true);

        var first = oauthLoginService.login(profile);
        var second = oauthLoginService.login(profile);

        assertThat(first.response().user().emailVerified()).isTrue();
        assertThat(second.response().user().id())
                .isEqualTo(first.response().user().id());
    }

    @Test
    void linksToAnExistingVerifiedAccountAndKeepsItsPassword() {
        String email = uniqueEmail();
        registerAndVerify(email);
        Session local = signIn(email);

        var oauth = oauthLoginService.login(profile(email, true));

        assertThat(oauth.response().user().id()).isEqualTo(local.userId());
        signIn(email);
    }

    @Test
    void discardsThePasswordOfAnUnverifiedAccountWhenLinking() {
        String email = uniqueEmail();
        register(email);

        oauthLoginService.login(profile(email, true));

        post("/api/v1/auth/login", new LoginRequest(email, PASSWORD))
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void rejectsAnEmailTheProviderHasNotVerified() {
        var profile = profile(uniqueEmail(), false);

        assertThatThrownBy(() -> oauthLoginService.login(profile)).isInstanceOf(ApplicationException.class);
    }

    @Test
    void redirectsToTheProviderAndStoresTheRequestInACookie() throws Exception {
        try (var http = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(
                    URI.create("http://localhost:" + port + "/oauth2/authorization/google"))
                    .build();

            var response = http.send(request, HttpResponse.BodyHandlers.discarding());

            assertThat(response.statusCode()).isEqualTo(302);
            assertThat(response.headers().firstValue("Location").orElseThrow())
                    .startsWith("https://accounts.google.com/");
            assertThat(response.headers().allValues("Set-Cookie"))
                    .anyMatch(cookie -> cookie.startsWith("oauth_request=") && cookie.contains("HttpOnly"));
        }
    }

    private OAuthProfile profile(String email, boolean verified) {
        return new OAuthProfile(IdentityProvider.GOOGLE, UUID.randomUUID().toString(), email, verified, "OAuth User");
    }
}
