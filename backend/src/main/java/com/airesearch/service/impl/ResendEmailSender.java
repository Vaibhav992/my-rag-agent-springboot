package com.airesearch.service.impl;

import com.airesearch.config.EmailProperties;
import com.airesearch.service.EmailSender;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(name = "app.email.provider", havingValue = "resend")
public class ResendEmailSender implements EmailSender {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final RestClient restClient;
    private final String from;

    public ResendEmailSender(EmailProperties properties) {
        Assert.hasText(properties.resendApiKey(), "RESEND_API_KEY is required when EMAIL_PROVIDER is resend");
        var requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
        requestFactory.setReadTimeout(TIMEOUT);
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl("https://api.resend.com")
                .defaultHeaders(headers -> headers.setBearerAuth(properties.resendApiKey()))
                .build();
        this.from = properties.from();
    }

    @Override
    public void send(String recipient, String subject, String body) {
        restClient
                .post()
                .uri("/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ResendMessage(from, List.of(recipient), subject, body))
                .retrieve()
                .toBodilessEntity();
    }

    private record ResendMessage(String from, List<String> to, String subject, String text) {}
}
