package com.airesearch.security;

import com.airesearch.config.SecuritySettings.OAuthProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.stereotype.Component;

@Component
public class OAuthClients {

    private final List<ClientRegistration> registrations = new ArrayList<>();

    public OAuthClients(OAuthProperties properties) {
        register(CommonOAuth2Provider.GOOGLE, "google", properties.google());
        register(CommonOAuth2Provider.GITHUB, "github", properties.github(), "read:user", "user:email");
    }

    public Optional<ClientRegistrationRepository> repository() {
        if (registrations.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new InMemoryClientRegistrationRepository(registrations));
    }

    private void register(CommonOAuth2Provider provider, String id, OAuthProperties.Client client, String... scopes) {
        if (!client.isConfigured()) {
            return;
        }

        var builder = provider.getBuilder(id).clientId(client.clientId()).clientSecret(client.clientSecret());
        if (scopes.length > 0) {
            builder.scope(scopes);
        }
        registrations.add(builder.build());
    }
}
