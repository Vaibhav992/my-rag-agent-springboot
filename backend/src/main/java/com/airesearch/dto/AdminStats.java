package com.airesearch.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record AdminStats(
        Instant from,
        Users users,
        Map<String, Long> documents,
        Answers answers,
        Map<String, Long> agentRuns,
        Usage usage,
        Purchases purchases,
        List<Day> daily) {

    public record Users(long total, long joined, long verified, long disabled, long asking) {}

    public record Answers(
            long total,
            long delivered,
            long withheld,
            long refused,
            long reportedWrong,
            BigDecimal averageConfidence,
            long averageLatencyMillis) {}

    public record Usage(
            long inputTokens,
            long outputTokens,
            BigDecimal providerCostUsd,
            BigDecimal platformCostUsd,
            long creditsCharged) {}

    public record Purchases(long paid, long creditsSold, long amountMinor) {}

    public record Day(LocalDate date, long answers, long delivered) {}
}
