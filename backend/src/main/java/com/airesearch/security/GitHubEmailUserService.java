package com.airesearch.security;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GitHubEmailUserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    static final String VERIFIED_EMAIL = "verified_email";

    private static final String GITHUB = "github";
    private static final String EMAILS_URL = "https://api.github.com/user/emails";

    private final DefaultOAuth2UserService delegate = new DefaultOAuth2UserService();
    private final RestClient restClient = RestClient.create();

    @Override
    public OAuth2User loadUser(OAuth2UserRequest request) {
        OAuth2User user = delegate.loadUser(request);
        var registration = request.getClientRegistration();

        if (!GITHUB.equals(registration.getRegistrationId())) {
            return user;
        }

        Map<String, Object> attributes = new HashMap<>(user.getAttributes());
        primaryVerifiedEmail(request).ifPresent(email -> attributes.put(VERIFIED_EMAIL, email));

        String nameAttribute = registration.getProviderDetails().getUserInfoEndpoint().getUserNameAttributeName();

        return new DefaultOAuth2User(user.getAuthorities(), attributes, nameAttribute);
    }

    private Optional<String> primaryVerifiedEmail(OAuth2UserRequest request) {
        String accessToken = request.getAccessToken().getTokenValue();

        List<GitHubEmail> emails = restClient
                .get()
                .uri(EMAILS_URL)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});

        return Optional.ofNullable(emails).stream()
                .flatMap(List::stream)
                .filter(email -> email.primary() && email.verified())
                .map(GitHubEmail::email)
                .findFirst();
    }

    private record GitHubEmail(String email, boolean primary, boolean verified) {}
}
