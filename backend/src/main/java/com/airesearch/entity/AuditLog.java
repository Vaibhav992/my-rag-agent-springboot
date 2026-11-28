package com.airesearch.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
@Table(name = "audit_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private Instant occurredAt;

    private UUID actorId;

    @Enumerated(EnumType.STRING)
    private AuditAction action;

    private String targetType;

    private String targetId;

    private String ipAddress;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> details;

    public static AuditLog create(
            AuditAction action,
            UUID actorId,
            String targetType,
            String targetId,
            String ipAddress,
            Map<String, String> details) {
        AuditLog entry = new AuditLog();
        entry.occurredAt = Instant.now();
        entry.action = action;
        entry.actorId = actorId;
        entry.targetType = targetType;
        entry.targetId = targetId;
        entry.ipAddress = ipAddress;
        entry.details = Map.copyOf(details);
        return entry;
    }
}
