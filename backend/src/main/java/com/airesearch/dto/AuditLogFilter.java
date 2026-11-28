package com.airesearch.dto;

import com.airesearch.entity.AuditAction;
import java.time.Instant;
import java.util.UUID;

public record AuditLogFilter(UUID actorId, AuditAction action, Instant from, Instant to) {}
