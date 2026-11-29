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
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "provider_usage")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProviderUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID userId;

    private String operationId;

    private String model;

    @Enumerated(EnumType.STRING)
    private KeySource keySource;

    @Enumerated(EnumType.STRING)
    private UsageOutcome outcome;

    private long inputTokens;

    private long outputTokens;

    private BigDecimal providerCostUsd;

    private long creditsCharged;

    private Instant createdAt;

    @Builder
    private ProviderUsage(
            UUID userId,
            String operationId,
            String model,
            KeySource keySource,
            UsageOutcome outcome,
            long inputTokens,
            long outputTokens,
            BigDecimal providerCostUsd,
            long creditsCharged) {
        this.userId = userId;
        this.operationId = operationId;
        this.model = model;
        this.keySource = keySource;
        this.outcome = outcome;
        this.inputTokens = inputTokens;
        this.outputTokens = outputTokens;
        this.providerCostUsd = providerCostUsd;
        this.creditsCharged = creditsCharged;
        this.createdAt = Instant.now();
    }

    public enum UsageOutcome {
        DELIVERED,
        WITHHELD,
        FAILED
    }

    public enum KeySource {
        PLATFORM,
        OWN
    }
}
