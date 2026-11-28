package com.airesearch.dto;

import com.airesearch.entity.DocumentStatus;
import java.time.Instant;
import java.util.UUID;

public record DocumentResponse(
        UUID id,
        String fileName,
        long sizeBytes,
        DocumentStatus status,
        int progressPercent,
        Integer pageCount,
        int chunkCount,
        String failureReason,
        Instant createdAt) {}
