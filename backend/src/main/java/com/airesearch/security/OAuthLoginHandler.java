package com.airesearch.security;

import com.airesearch.config.PlatformSettings.AppProperties;
import com.airesearch.dto.AuthDtos.OAuthProfile;
import com.airesearch.dto.AuthDtos.SessionTokens;
import com.airesearch.entity.UserIdentity.IdentityProvider;
import com.airesearch.exception.ApplicationException;
import com.airesearch.service.OAuthLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OAuthLoginHandler implements AuthenticationSuccessHandler, AuthenticationFailureHandler {

    private final OAuthLoginService loginService;
    private final RefreshCookies refreshCookies;
    private final AppProperties properties;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException {
        try {
            SessionTokens tokens = loginService.login(profileOf((OAuth2AuthenticationToken) authentication));
            String cookie = refreshCookies.create(tokens.refreshToken()).toString();

            response.addHeader(HttpHeaders.SET_COOKIE, cookie);
            response.sendRedirect(properties.frontendUrl() + "/oauth/success");
        } catch (ApplicationException exception) {
            redirectToError(response, exception.errorCode().name());
        }
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        log.warn("OAuth sign-in failed: {}", exception.getMessage());
        redirectToError(response, "OAUTH_FAILED");
    }

    private void redirectToError(HttpServletResponse response, String code) throws IOException {
        response.sendRedirect(properties.frontendUrl() + "/login?error=" + code);
    }

    private OAuthProfile profileOf(OAuth2AuthenticationToken authentication) {
        String registrationId = authentication.getAuthorizedClientRegistrationId();
        var provider = IdentityProvider.valueOf(registrationId.toUpperCase(Locale.ROOT));
        OAuth2User user = authentication.getPrincipal();

        if (user instanceof OidcUser oidcUser) {
            return fromOidcUser(provider, oidcUser);
        }
        return fromGitHubUser(provider, user);
    }

    private OAuthProfile fromOidcUser(IdentityProvider provider, OidcUser user) {
        return new OAuthProfile(
                provider,
                user.getSubject(),
                user.getEmail(),
                Boolean.TRUE.equals(user.getEmailVerified()),
                user.getFullName());
    }

    private OAuthProfile fromGitHubUser(IdentityProvider provider, OAuth2User user) {
        Object id = user.getAttribute("id");
        String email = user.getAttribute(GitHubEmailUserService.VERIFIED_EMAIL);
        String name = user.getAttribute("name");
        if (name == null) {
            name = user.getAttribute("login");
        }

        return new OAuthProfile(provider, String.valueOf(id), email, email != null, name);
    }
}
