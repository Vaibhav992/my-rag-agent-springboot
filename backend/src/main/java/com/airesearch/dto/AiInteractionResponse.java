package com.airesearch.dto;

import com.airesearch.entity.AnswerStatus;
import com.airesearch.entity.Citation;
import com.airesearch.entity.KeySource;
import com.airesearch.entity.ReviewLabel;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AiInteractionResponse(
        UUID id,
        UUID userId,
        UUID workspaceId,
        String question,
        String answer,
        AnswerStatus outcome,
        String reason,
        List<Citation> sources,
        String model,
        KeySource keySource,
        long inputTokens,
        long outputTokens,
        long credits,
        BigDecimal confidence,
        String verifier,
        long latencyMillis,
        Instant flaggedAt,
        ReviewLabel reviewLabel,
        Instant createdAt) {}
