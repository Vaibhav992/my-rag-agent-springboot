package com.airesearch.service;

import java.util.UUID;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface LiveEventService {

    SseEmitter subscribe(UUID userId);

    void publish(UUID userId, String type, Object data);

    boolean isOnline(UUID userId);

    void deliverLocally(String message);

    void heartbeat();

    void disconnectAll();
}
