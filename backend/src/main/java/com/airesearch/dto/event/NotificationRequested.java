package com.airesearch.dto.event;

import com.airesearch.entity.NotificationType;
import java.util.UUID;

public record NotificationRequested(
        UUID userId, NotificationType kind, String title, String message, UUID resourceId) implements DomainEvent {

    public static final String TYPE = "notification.requested";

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
