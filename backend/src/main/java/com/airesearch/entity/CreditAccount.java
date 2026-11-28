package com.airesearch.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "credit_account")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CreditAccount {

    @Id
    private UUID userId;

    private long balance;

    private Instant updatedAt;

    public boolean canAfford(long amount) {
        return balance >= amount;
    }

    public void credit(long amount) {
        requirePositive(amount);
        balance = Math.addExact(balance, amount);
        updatedAt = Instant.now();
    }

    public void debit(long amount) {
        requirePositive(amount);
        if (!canAfford(amount)) {
            throw new IllegalStateException("Balance cannot become negative");
        }
        balance -= amount;
        updatedAt = Instant.now();
    }

    private void requirePositive(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
    }
}
