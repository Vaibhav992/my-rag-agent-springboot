package com.airesearch.dto;

import com.airesearch.entity.AuditAction;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        Instant occurredAt,
        UUID actorId,
        AuditAction action,
        String targetType,
        String targetId,
        String ipAddress,
        Map<String, String> details) {}
