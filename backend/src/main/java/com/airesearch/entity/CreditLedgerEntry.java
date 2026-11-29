package com.airesearch.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "credit_ledger")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CreditLedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID userId;

    @Enumerated(EnumType.STRING)
    private LedgerEntryType type;

    private long amount;

    private long balanceAfter;

    private String operationId;

    private String description;

    private Instant createdAt;

    public static CreditLedgerEntry record(
            CreditAccount account, LedgerEntryType type, long signedAmount, String operationId, String description) {
        CreditLedgerEntry entry = new CreditLedgerEntry();
        entry.userId = account.getUserId();
        entry.type = type;
        entry.amount = signedAmount;
        entry.balanceAfter = account.getBalance();
        entry.operationId = operationId;
        entry.description = description;
        entry.createdAt = Instant.now();
        return entry;
    }

    public enum LedgerEntryType {
        GRANT,
        RESERVE,
        REFUND,
        EXTRA_CHARGE
    }
}
