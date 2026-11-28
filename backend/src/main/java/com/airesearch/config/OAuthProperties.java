package com.airesearch.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

@ConfigurationProperties("app.oauth")
public record OAuthProperties(Client google, Client github) {

    public record Client(String clientId, String clientSecret) {

        public boolean isConfigured() {
            return StringUtils.hasText(clientId) && StringUtils.hasText(clientSecret);
        }
    }
}
