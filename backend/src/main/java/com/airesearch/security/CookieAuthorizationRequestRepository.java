package com.airesearch.security;

import com.airesearch.config.SecuritySettings.SecurityProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;
import tools.jackson.databind.json.JsonMapper;

@Component
public class CookieAuthorizationRequestRepository
        implements
            AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    static final String COOKIE_NAME = "oauth_request";
    private static final Duration LIFETIME = Duration.ofMinutes(5);
    private static final String ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final JsonMapper jsonMapper;
    private final SecretKeySpec signingKey;
    private final boolean secureCookies;

    public CookieAuthorizationRequestRepository(JsonMapper jsonMapper, SecurityProperties properties) {
        this.jsonMapper = jsonMapper;
        this.signingKey = new SecretKeySpec(
                ("oauth-request:" + properties.jwtSecret()).getBytes(StandardCharsets.UTF_8), ALGORITHM);
        this.secureCookies = properties.secureCookies();
    }

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, COOKIE_NAME);
        return cookie == null ? null : read(cookie.getValue());
    }

    @Override
    public void saveAuthorizationRequest(
            OAuth2AuthorizationRequest authorizationRequest, HttpServletRequest request, HttpServletResponse response) {
        if (authorizationRequest == null) {
            write(response, "", Duration.ZERO);
            return;
        }
        byte[] json = jsonMapper.writeValueAsBytes(StoredRequest.from(authorizationRequest));
        write(response, ENCODER.encodeToString(json) + "." + ENCODER.encodeToString(sign(json)), LIFETIME);
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(
            HttpServletRequest request, HttpServletResponse response) {
        OAuth2AuthorizationRequest authorizationRequest = loadAuthorizationRequest(request);
        write(response, "", Duration.ZERO);
        return authorizationRequest;
    }

    private OAuth2AuthorizationRequest read(String value) {
        String[] parts = value.split("\\.");
        if (parts.length != 2) {
            return null;
        }
        try {
            byte[] json = DECODER.decode(parts[0]);
            if (!MessageDigest.isEqual(sign(json), DECODER.decode(parts[1]))) {
                return null;
            }
            return jsonMapper.readValue(json, StoredRequest.class).toAuthorizationRequest();
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private void write(HttpServletResponse response, String value, Duration maxAge) {
        var cookie = ResponseCookie.from(COOKIE_NAME, value)
                .httpOnly(true)
                .secure(secureCookies)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private byte[] sign(byte[] content) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(signingKey);
            return Arrays.copyOf(mac.doFinal(content), mac.getMacLength());
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private record StoredRequest(
            String authorizationUri,
            String clientId,
            String redirectUri,
            Set<String> scopes,
            String state,
            String authorizationRequestUri,
            Map<String, Object> additionalParameters,
            Map<String, Object> attributes) {

        static StoredRequest from(OAuth2AuthorizationRequest request) {
            return new StoredRequest(
                    request.getAuthorizationUri(),
                    request.getClientId(),
                    request.getRedirectUri(),
                    request.getScopes(),
                    request.getState(),
                    request.getAuthorizationRequestUri(),
                    request.getAdditionalParameters(),
                    request.getAttributes());
        }

        OAuth2AuthorizationRequest toAuthorizationRequest() {
            return OAuth2AuthorizationRequest.authorizationCode()
                    .authorizationUri(authorizationUri)
                    .clientId(clientId)
                    .redirectUri(redirectUri)
                    .scopes(scopes)
                    .state(state)
                    .authorizationRequestUri(authorizationRequestUri)
                    .additionalParameters(additionalParameters)
                    .attributes(values -> values.putAll(attributes))
                    .build();
        }
    }
}
