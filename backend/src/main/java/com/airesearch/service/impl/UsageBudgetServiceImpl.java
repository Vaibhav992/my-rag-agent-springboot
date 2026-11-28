package com.airesearch.service.impl;

import com.airesearch.config.UsageLimitProperties;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.service.UsageBudgetService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class UsageBudgetServiceImpl implements UsageBudgetService {

    private static final Duration COUNTER_LIFETIME = Duration.ofDays(2);
    private static final int MICRO_DOLLAR_DIGITS = 6;

    private final StringRedisTemplate redis;
    private final UsageLimitProperties limits;

    @Override
    public void hold(UUID userId, long tokens, BigDecimal costUsd) {
        long microDollars = toMicroDollars(costUsd);
        long userTokens = add(userTokensKey(userId), tokens);

        if (userTokens > limits.userDailyTokens()) {
            add(userTokensKey(userId), -tokens);
            throw new ApplicationException(ErrorCode.BUDGET_EXCEEDED, "Your daily token limit is reached");
        }

        long platformSpend = add(platformSpendKey(), microDollars);
        if (platformSpend > toMicroDollars(limits.platformDailySpendUsd())) {
            add(platformSpendKey(), -microDollars);
            add(userTokensKey(userId), -tokens);
            log.warn("Platform daily spend limit reached");
            throw new ApplicationException(
                    ErrorCode.BUDGET_EXCEEDED, "Platform keys are paused for today, use your own API key");
        }
    }

    @Override
    public void adjust(UUID userId, long tokenDifference, BigDecimal costDifferenceUsd) {
        try {
            add(userTokensKey(userId), tokenDifference);
            add(platformSpendKey(), toMicroDollars(costDifferenceUsd));
        } catch (ApplicationException exception) {
            log.warn("Daily counters were not corrected for user {}", userId);
        }
    }

    private long add(String key, long amount) {
        try {
            Long total = redis.opsForValue().increment(key, amount);
            redis.expire(key, COUNTER_LIFETIME);
            return total == null ? 0 : total;
        } catch (DataAccessException exception) {
            log.error("Spending limits cannot be checked", exception);
            throw new ApplicationException(
                    ErrorCode.SERVICE_UNAVAILABLE, "Spending limits cannot be checked right now");
        }
    }

    private long toMicroDollars(BigDecimal usd) {
        return usd.movePointRight(MICRO_DOLLAR_DIGITS)
                .setScale(0, RoundingMode.CEILING)
                .longValueExact();
    }

    private String userTokensKey(UUID userId) {
        return "budget:tokens:" + today() + ":" + userId;
    }

    private String platformSpendKey() {
        return "budget:spend:" + today();
    }

    private LocalDate today() {
        return LocalDate.now(ZoneOffset.UTC);
    }
}
