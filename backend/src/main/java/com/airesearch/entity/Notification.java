package com.airesearch.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "notification")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID userId;

    @Enumerated(EnumType.STRING)
    private NotificationType type;

    private String title;

    private String message;

    private UUID resourceId;

    private Instant readAt;

    private Instant createdAt;

    public static Notification create(
            UUID userId, NotificationType type, String title, String message, UUID resourceId) {
        Notification notification = new Notification();
        notification.userId = userId;
        notification.type = type;
        notification.title = title;
        notification.message = message;
        notification.resourceId = resourceId;
        notification.createdAt = Instant.now();
        return notification;
    }

    public void markRead() {
        if (readAt == null) {
            readAt = Instant.now();
        }
    }

    public enum NotificationType {
        DOCUMENT_READY,
        DOCUMENT_FAILED,
        DOCUMENT_PAUSED,
        AGENT_RUN_FINISHED,
        CREDITS_PURCHASED
    }
}
