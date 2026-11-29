package com.airesearch.controller;

import com.airesearch.dto.NotificationDtos.NotificationResponse;
import com.airesearch.dto.NotificationDtos.UnreadCountResponse;
import com.airesearch.dto.PageResponse;
import com.airesearch.security.CurrentUserId;
import com.airesearch.service.LiveEventService;
import com.airesearch.service.NotificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final LiveEventService liveEventService;

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter stream(@CurrentUserId UUID userId) {
        return liveEventService.subscribe(userId);
    }

    @GetMapping
    PageResponse<NotificationResponse> list(
            @CurrentUserId UUID userId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return notificationService.list(userId, page, size);
    }

    @GetMapping("/unread-count")
    UnreadCountResponse unreadCount(@CurrentUserId UUID userId) {
        return notificationService.unreadCount(userId);
    }

    @PostMapping("/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(@CurrentUserId UUID userId, @PathVariable UUID notificationId) {
        notificationService.markRead(userId, notificationId);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markAllRead(@CurrentUserId UUID userId) {
        notificationService.markAllRead(userId);
    }
}
