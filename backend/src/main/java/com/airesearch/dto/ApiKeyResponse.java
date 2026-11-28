package com.airesearch.dto;

import com.airesearch.entity.ApiProvider;
import java.time.Instant;

public record ApiKeyResponse(ApiProvider provider, String lastFour, Instant createdAt, Instant updatedAt) {}
