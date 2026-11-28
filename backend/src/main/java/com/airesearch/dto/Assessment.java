package com.airesearch.dto;

import com.airesearch.entity.AnswerStatus;
import com.airesearch.entity.Citation;
import java.math.BigDecimal;
import java.util.List;

public record Assessment(
        AnswerStatus status,
        String reason,
        List<Citation> citations,
        BigDecimal confidence,
        String verifier,
        TokenUsage verifierUsage) {

    public boolean isDelivered() {
        return status == AnswerStatus.DELIVERED;
    }
}
