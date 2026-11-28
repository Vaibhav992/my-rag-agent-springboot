package com.airesearch.dto.event;

import com.airesearch.entity.TokenPurpose;
import java.util.UUID;

public record EmailRequested(UUID userId, TokenPurpose purpose) implements DomainEvent {

    public static final String TYPE = "email.requested";

    @Override
    public String topic() {
        return Topics.NOTIFICATIONS;
    }

    @Override
    public String key() {
        return userId.toString();
    }

    @Override
    public String type() {
        return TYPE;
    }
}
