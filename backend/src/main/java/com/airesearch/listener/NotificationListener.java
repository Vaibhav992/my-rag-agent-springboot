package com.airesearch.listener;

import com.airesearch.dto.event.EmailRequested;
import com.airesearch.dto.event.EventEnvelope;
import com.airesearch.dto.event.Topics;
import com.airesearch.service.AccountEmailService;
import com.airesearch.service.IdempotentEventProcessor;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class NotificationListener {

    private static final String EMAIL_CONSUMER = "account-email";

    private final IdempotentEventProcessor processor;
    private final AccountEmailService accountEmails;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = Topics.NOTIFICATIONS)
    void onNotification(String message) {
        EventEnvelope envelope = jsonMapper.readValue(message, EventEnvelope.class);
        if (EmailRequested.TYPE.equals(envelope.type())) {
            EmailRequested request = jsonMapper.treeToValue(envelope.payload(), EmailRequested.class);
            processor.processOnce(EMAIL_CONSUMER, envelope.eventId(), () -> accountEmails.send(request));
        }
    }
}
