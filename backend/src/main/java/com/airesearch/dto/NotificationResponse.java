package com.airesearch.dto;

import com.airesearch.entity.NotificationType;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        NotificationType type,
        String title,
        String message,
        UUID resourceId,
        Instant readAt,
        Instant createdAt) {}
