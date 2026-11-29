package com.airesearch.service;

import com.airesearch.config.PlatformSettings.AppProperties;
import com.airesearch.dto.NotificationDtos.NotificationResponse;
import com.airesearch.dto.NotificationDtos.UnreadCountResponse;
import com.airesearch.dto.PageResponse;
import com.airesearch.dto.event.Events.NotificationRequested;
import com.airesearch.entity.Notification;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.repository.NotificationRepository;
import com.airesearch.repository.UserRepository;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final String CONSUMER = "in-app-notification";
    private static final String LIVE_EVENT = "notification";

    private final NotificationRepository notifications;
    private final IdempotentEventProcessor processor;
    private final LiveEventService liveEvents;
    private final UserRepository users;
    private final EmailSender emailSender;
    private final AppProperties properties;

    public void deliver(UUID eventId, NotificationRequested request) {
        var stored = new AtomicReference<Notification>();

        processor.processOnce(CONSUMER, eventId, () -> stored.set(notifications.save(Notification.create(
                request.userId(),
                request.kind(),
                request.title(),
                request.message(),
                request.resourceId()))));

        Notification notification = stored.get();
        if (notification == null) {
            return;
        }
        if (liveEvents.isOnline(request.userId())) {
            liveEvents.publish(request.userId(), LIVE_EVENT, NotificationResponse.from(notification));
        } else {
            email(request);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(UUID userId, int page, int size) {
        var newestFirst = PageRequest.of(page, size, Sort.by("createdAt").descending());

        return PageResponse.from(
                notifications.findByUserId(userId, newestFirst).map(NotificationResponse::from));
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse unreadCount(UUID userId) {
        return new UnreadCountResponse(notifications.countByUserIdAndReadAtIsNull(userId));
    }

    @Transactional
    public void markRead(UUID userId, UUID notificationId) {
        notifications.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "Notification not found"))
                .markRead();
    }

    @Transactional
    public void markAllRead(UUID userId) {
        notifications.markAllRead(userId, Instant.now());
    }

    private void email(NotificationRequested request) {
        users.findById(request.userId()).ifPresent(user -> {
            String body = request.message() + "\n\nOpen the app: " + properties.frontendUrl() + "\n";
            try {
                emailSender.send(user.getEmail(), request.title(), body);
            } catch (RuntimeException exception) {
                log.warn("The notification email for user {} could not be sent", user.getId(), exception);
            }
        });
    }
}
