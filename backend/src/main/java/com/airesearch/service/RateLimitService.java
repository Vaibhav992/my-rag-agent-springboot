package com.airesearch.service;

import java.time.Duration;
import java.util.Optional;

public interface RateLimitService {

    Optional<Duration> tryConsume(String key, int capacity, Duration period);
}
