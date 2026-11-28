package com.airesearch.dto;

import com.airesearch.entity.KeySource;
import java.util.UUID;

public record MeteredOperation(
        UUID userId,
        String operationId,
        String model,
        KeySource keySource,
        TokenUsage estimate) {

    public boolean usesPlatformKey() {
        return keySource == KeySource.PLATFORM;
    }
}
