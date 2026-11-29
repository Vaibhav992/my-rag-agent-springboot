package com.airesearch.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.airesearch.config.SecuritySettings.SecurityProperties;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import tools.jackson.databind.json.JsonMapper;

class CookieAuthorizationRequestRepositoryTest {

    private final CookieAuthorizationRequestRepository repository = new CookieAuthorizationRequestRepository(
            JsonMapper.builder().build(),
            new SecurityProperties(
                    "test-secret",
                    Duration.ofMinutes(15),
                    Duration.ofDays(14),
                    false,
                    5,
                    Duration.ofMinutes(15),
                    List.of(),
                    ""));

    private final OAuth2AuthorizationRequest authorizationRequest = OAuth2AuthorizationRequest.authorizationCode()
            .authorizationUri("https://provider.test/authorize")
            .clientId("client")
            .redirectUri("http://localhost:8080/login/oauth2/code/google")
            .state("state-value")
            .attributes(attributes -> attributes.put("registration_id", "google"))
            .build();

    @Test
    void restoresTheRequestItStored() {
        var restored = repository.loadAuthorizationRequest(requestWith(storedCookieValue()));

        assertThat(restored.getState()).isEqualTo("state-value");
        assertThat(restored.<String>getAttribute("registration_id")).isEqualTo("google");
    }

    @Test
    void ignoresATamperedCookie() {
        String value = storedCookieValue();
        String tampered = (value.startsWith("A") ? "B" : "A") + value.substring(1);

        assertThat(repository.loadAuthorizationRequest(requestWith(tampered))).isNull();
    }

    private String storedCookieValue() {
        var response = new MockHttpServletResponse();
        repository.saveAuthorizationRequest(authorizationRequest, new MockHttpServletRequest(), response);
        String header = response.getHeader("Set-Cookie");
        return header.substring(header.indexOf('=') + 1, header.indexOf(';'));
    }

    private MockHttpServletRequest requestWith(String value) {
        var request = new MockHttpServletRequest();
        request.setCookies(new Cookie(CookieAuthorizationRequestRepository.COOKIE_NAME, value));
        return request;
    }
}
