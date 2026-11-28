package com.airesearch.service.impl;

import com.airesearch.config.LiveEventsConfig;
import com.airesearch.service.LiveEventService;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class LiveEventServiceImpl implements LiveEventService {

    private static final Duration CONNECTION_LIFETIME = Duration.ofMinutes(30);
    private static final Duration PRESENCE_LIFETIME = Duration.ofSeconds(60);

    private final Map<UUID, Set<SseEmitter>> connections = new ConcurrentHashMap<>();
    private final StringRedisTemplate redis;
    private final JsonMapper jsonMapper;

    @Override
    public SseEmitter subscribe(UUID userId) {
        var emitter = new SseEmitter(CONNECTION_LIFETIME.toMillis());
        connections.computeIfAbsent(userId, ignored -> ConcurrentHashMap.newKeySet()).add(emitter);

        emitter.onCompletion(() -> remove(userId, emitter));
        emitter.onTimeout(emitter::complete);
        emitter.onError(failure -> remove(userId, emitter));

        send(userId, emitter, SseEmitter.event().name("connected").data("ok"));
        markPresent(userId);
        return emitter;
    }

    @Override
    public void publish(UUID userId, String type, Object data) {
        try {
            String message = jsonMapper.writeValueAsString(new LiveMessage(userId, type, data));
            redis.convertAndSend(LiveEventsConfig.CHANNEL, message);
        } catch (DataAccessException exception) {
            log.warn("A live event of type {} could not be published", type);
        }
    }

    @Override
    public boolean isOnline(UUID userId) {
        try {
            return Boolean.TRUE.equals(redis.hasKey(presenceKey(userId)));
        } catch (DataAccessException exception) {
            return false;
        }
    }

    @Override
    public void deliverLocally(String message) {
        JsonNode node = jsonMapper.readTree(message);
        UUID userId = UUID.fromString(node.get("userId").asString());
        String type = node.get("type").asString();
        String data = jsonMapper.writeValueAsString(node.get("data"));

        connections.getOrDefault(userId, Set.of())
                .forEach(emitter -> send(
                        userId,
                        emitter,
                        SseEmitter.event().name(type).data(data, MediaType.TEXT_PLAIN)));
    }

    @Override
    @Scheduled(fixedDelayString = "PT20S")
    public void heartbeat() {
        connections.forEach((userId, emitters) -> {
            emitters.forEach(emitter -> send(userId, emitter, SseEmitter.event().comment("keep-alive")));
            if (!emitters.isEmpty()) {
                markPresent(userId);
            }
        });
    }

    @Override
    @EventListener(ContextClosedEvent.class)
    public void disconnectAll() {
        connections.values().forEach(emitters -> emitters.forEach(SseEmitter::complete));
        connections.clear();
    }

    private void send(UUID userId, SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            emitter.send(event);
        } catch (IOException | IllegalStateException disconnected) {
            remove(userId, emitter);
        }
    }

    private void remove(UUID userId, SseEmitter emitter) {
        connections.computeIfPresent(userId, (ignored, emitters) -> {
            emitters.remove(emitter);
            return emitters.isEmpty() ? null : emitters;
        });
    }

    private void markPresent(UUID userId) {
        try {
            redis.opsForValue().set(presenceKey(userId), "online", PRESENCE_LIFETIME);
        } catch (DataAccessException exception) {
            log.warn("Presence could not be recorded");
        }
    }

    private String presenceKey(UUID userId) {
        return "presence:" + userId;
    }

    private record LiveMessage(UUID userId, String type, Object data) {}
}
