package com.airesearch.entity;

import com.airesearch.entity.ChatMessage.Citation;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "agent_run")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AgentRun {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID workspaceId;

    private UUID userId;

    private String goal;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<UUID> documentIds;

    @Enumerated(EnumType.STRING)
    private AgentRunStatus status;

    private String result;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<Citation> citations;

    private String failureReason;

    private BigDecimal confidence;

    private long credits;

    private Instant createdAt;

    private Instant startedAt;

    private Instant finishedAt;

    public static AgentRun queue(UUID workspaceId, UUID userId, String goal, List<UUID> documentIds) {
        AgentRun run = new AgentRun();
        run.workspaceId = workspaceId;
        run.userId = userId;
        run.goal = goal;
        run.documentIds = List.copyOf(documentIds);
        run.citations = List.of();
        run.status = AgentRunStatus.QUEUED;
        run.createdAt = Instant.now();
        return run;
    }

    public void start() {
        status = AgentRunStatus.RUNNING;
        startedAt = Instant.now();
    }

    public void complete(String report, List<Citation> used, BigDecimal score, long charged) {
        result = report;
        citations = List.copyOf(used);
        confidence = score;
        credits = charged;
        finish(AgentRunStatus.COMPLETED, null);
    }

    public void withhold(String reason, BigDecimal score) {
        confidence = score;
        finish(AgentRunStatus.WITHHELD, reason);
    }

    public void fail(String reason) {
        finish(AgentRunStatus.FAILED, reason);
    }

    public void cancel() {
        finish(AgentRunStatus.CANCELLED, "Cancelled by the user");
    }

    private void finish(AgentRunStatus finalStatus, String reason) {
        status = finalStatus;
        failureReason = reason == null ? null : reason.substring(0, Math.min(reason.length(), 300));
        finishedAt = Instant.now();
    }

    public enum AgentRunStatus {
        QUEUED,
        RUNNING,
        COMPLETED,
        WITHHELD,
        FAILED,
        CANCELLED;

        public boolean isFinished() {
            return this != QUEUED && this != RUNNING;
        }
    }
}
