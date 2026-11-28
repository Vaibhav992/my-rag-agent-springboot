package com.airesearch.service;

import com.airesearch.dto.NotificationResponse;
import com.airesearch.dto.PageResponse;
import com.airesearch.dto.UnreadCountResponse;
import com.airesearch.dto.event.NotificationRequested;
import java.util.UUID;

public interface NotificationService {

    void deliver(UUID eventId, NotificationRequested request);

    PageResponse<NotificationResponse> list(UUID userId, int page, int size);

    UnreadCountResponse unreadCount(UUID userId);

    void markRead(UUID userId, UUID notificationId);

    void markAllRead(UUID userId);
}
