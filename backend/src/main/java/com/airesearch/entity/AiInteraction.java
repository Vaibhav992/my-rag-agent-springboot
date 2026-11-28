package com.airesearch.entity;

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
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "ai_interaction")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AiInteraction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID userId;

    private UUID workspaceId;

    private UUID chatId;

    private UUID messageId;

    private String question;

    private String answer;

    @Enumerated(EnumType.STRING)
    private AnswerStatus outcome;

    private String reason;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<Citation> sources;

    private String model;

    @Enumerated(EnumType.STRING)
    private KeySource keySource;

    private long inputTokens;

    private long outputTokens;

    private long credits;

    private BigDecimal confidence;

    private String verifier;

    private long latencyMillis;

    private Instant flaggedAt;

    @Enumerated(EnumType.STRING)
    private ReviewLabel reviewLabel;

    private UUID reviewedBy;

    private Instant reviewedAt;

    private Instant createdAt;

    @Builder
    private AiInteraction(
            UUID userId,
            UUID workspaceId,
            UUID chatId,
            UUID messageId,
            String question,
            String answer,
            AnswerStatus outcome,
            String reason,
            List<Citation> sources,
            String model,
            KeySource keySource,
            long inputTokens,
            long outputTokens,
            long credits,
            BigDecimal confidence,
            String verifier,
            long latencyMillis) {
        this.userId = userId;
        this.workspaceId = workspaceId;
        this.chatId = chatId;
        this.messageId = messageId;
        this.question = question;
        this.answer = answer;
        this.outcome = outcome;
        this.reason = reason;
        this.sources = List.copyOf(sources);
        this.model = model;
        this.keySource = keySource;
        this.inputTokens = inputTokens;
        this.outputTokens = outputTokens;
        this.credits = credits;
        this.confidence = confidence;
        this.verifier = verifier;
        this.latencyMillis = latencyMillis;
        this.createdAt = Instant.now();
    }

    public void flag() {
        if (flaggedAt == null) {
            flaggedAt = Instant.now();
        }
    }

    public void review(UUID reviewer, ReviewLabel label) {
        reviewedBy = reviewer;
        reviewLabel = label;
        reviewedAt = Instant.now();
    }
}
