package com.airesearch.dto;

import com.airesearch.entity.Notification;
import com.airesearch.entity.Notification.NotificationType;
import java.time.Instant;
import java.util.UUID;

public final class NotificationDtos {

    private NotificationDtos() {}

    public record NotificationResponse(
            UUID id,
            NotificationType type,
            String title,
            String message,
            UUID resourceId,
            Instant readAt,
            Instant createdAt) {

        public static NotificationResponse from(Notification notification) {
            return new NotificationResponse(
                    notification.getId(),
                    notification.getType(),
                    notification.getTitle(),
                    notification.getMessage(),
                    notification.getResourceId(),
                    notification.getReadAt(),
                    notification.getCreatedAt());
        }
    }

    public record UnreadCountResponse(long unread) {}
}
