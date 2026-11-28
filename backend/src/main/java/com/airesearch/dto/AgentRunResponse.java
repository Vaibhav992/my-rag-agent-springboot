package com.airesearch.dto;

import com.airesearch.entity.AgentRunStatus;
import com.airesearch.entity.Citation;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AgentRunResponse(
        UUID id,
        String goal,
        AgentRunStatus status,
        String result,
        List<Citation> citations,
        String failureReason,
        BigDecimal confidence,
        long credits,
        Instant createdAt,
        Instant finishedAt) {}
