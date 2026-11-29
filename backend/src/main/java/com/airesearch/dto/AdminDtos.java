package com.airesearch.dto;

import com.airesearch.entity.AuditAction;
import com.airesearch.entity.AuditLog;
import com.airesearch.entity.User.UserStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class AdminDtos {

    private AdminDtos() {}

    public record AuditLogFilter(UUID actorId, AuditAction action, Instant from, Instant to) {}

    public record AuditLogResponse(
            UUID id,
            Instant occurredAt,
            UUID actorId,
            String actorEmail,
            AuditAction action,
            String targetType,
            String targetId,
            String ipAddress,
            Map<String, String> details) {

        public static AuditLogResponse from(AuditLog entry, String actorEmail) {
            return new AuditLogResponse(
                    entry.getId(),
                    entry.getOccurredAt(),
                    entry.getActorId(),
                    actorEmail,
                    entry.getAction(),
                    entry.getTargetType(),
                    entry.getTargetId(),
                    entry.getIpAddress(),
                    entry.getDetails());
        }
    }

    public record ChangeStatusRequest(@NotNull UserStatus status) {}

    public record RewrapResponse(int rewrapped, int keyVersion) {}
}
