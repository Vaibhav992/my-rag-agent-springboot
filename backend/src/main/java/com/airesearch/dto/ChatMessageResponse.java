package com.airesearch.dto;

import com.airesearch.entity.AnswerStatus;
import com.airesearch.entity.Citation;
import com.airesearch.entity.MessageRole;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ChatMessageResponse(
        UUID id,
        MessageRole role,
        AnswerStatus status,
        String content,
        List<Citation> citations,
        Instant createdAt) {}
