package com.airesearch.entity;

import com.airesearch.entity.ChatMessage.AnswerStatus;
import com.airesearch.entity.ProviderUsage.KeySource;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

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

    @Enumerated(EnumType.STRING)
    private AnswerStatus outcome;

    private String reason;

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

    private Instant createdAt;

    @Builder
    private AiInteraction(
            UUID userId,
            UUID workspaceId,
            UUID chatId,
            UUID messageId,
            AnswerStatus outcome,
            String reason,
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
        this.outcome = outcome;
        this.reason = reason;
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
}
