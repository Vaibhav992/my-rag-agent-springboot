package com.airesearch.dto;

import com.airesearch.entity.LedgerEntryType;
import java.time.Instant;

public record LedgerEntryResponse(
        LedgerEntryType type,
        long amount,
        long balanceAfter,
        String operationId,
        String description,
        Instant createdAt) {}
