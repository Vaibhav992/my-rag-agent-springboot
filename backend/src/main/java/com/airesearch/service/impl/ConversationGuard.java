package com.airesearch.service.impl;

import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConversationGuard {

    private static final Duration LOCK_LIFETIME = Duration.ofMinutes(3);
    private static final Duration WITHHELD_WINDOW = Duration.ofHours(1);
    private static final int MAX_WITHHELD_PER_WINDOW = 10;

    private final StringRedisTemplate redis;

    public interface Permit extends AutoCloseable {

        @Override
        void close();
    }

    public Permit acquire(UUID userId) {
        String lock = "answering:" + userId;
        Boolean acquired;
        try {
            acquired = redis.opsForValue().setIfAbsent(lock, "busy", LOCK_LIFETIME);
        } catch (DataAccessException exception) {
            throw new ApplicationException(ErrorCode.SERVICE_UNAVAILABLE, "Please try again shortly");
        }
        if (!Boolean.TRUE.equals(acquired)) {
            throw new ApplicationException(ErrorCode.CONFLICT, "Wait for your current question to finish");
        }
        return () -> redis.delete(lock);
    }

    public void requireNotCoolingDown(UUID userId) {
        String count = redis.opsForValue().get(withheldKey(userId));
        if (count != null && Integer.parseInt(count) >= MAX_WITHHELD_PER_WINDOW) {
            throw new ApplicationException(
                    ErrorCode.RATE_LIMITED, "Many answers could not be verified. Try again in a while");
        }
    }

    public void recordWithheld(UUID userId) {
        Long count = redis.opsForValue().increment(withheldKey(userId));
        if (count != null && count == 1) {
            redis.expire(withheldKey(userId), WITHHELD_WINDOW);
        }
    }

    private String withheldKey(UUID userId) {
        return "withheld:" + userId;
    }
}
