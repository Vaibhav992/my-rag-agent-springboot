package com.airesearch.dto;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record ChatSummary(UUID id, String title, Set<UUID> documentIds, Instant createdAt) {}
