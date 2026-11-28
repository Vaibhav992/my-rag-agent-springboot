package com.airesearch.dto;

import com.airesearch.entity.AnswerStatus;
import com.airesearch.entity.Citation;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AnswerResponse(
        UUID messageId,
        AnswerStatus status,
        String answer,
        List<Citation> citations,
        BigDecimal confidence,
        long creditsCharged) {}
