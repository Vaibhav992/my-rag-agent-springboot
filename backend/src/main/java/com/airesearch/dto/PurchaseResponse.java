package com.airesearch.dto;

import com.airesearch.entity.PurchaseStatus;
import java.time.Instant;
import java.util.UUID;

public record PurchaseResponse(
        UUID id,
        String packId,
        long credits,
        long amountMinor,
        String currency,
        PurchaseStatus status,
        Instant createdAt,
        Instant completedAt) {}
