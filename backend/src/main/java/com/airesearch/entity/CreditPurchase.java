package com.airesearch.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "credit_purchase")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CreditPurchase {

    @Id
    private UUID id;

    private UUID userId;

    private String packId;

    private long credits;

    private long amountMinor;

    private String currency;

    @Enumerated(EnumType.STRING)
    private PurchaseStatus status;

    private String stripeSessionId;

    private Instant createdAt;

    private Instant completedAt;

    public static CreditPurchase pending(UUID userId, String packId, long credits, long amountMinor, String currency) {
        CreditPurchase purchase = new CreditPurchase();
        purchase.id = UUID.randomUUID();
        purchase.userId = userId;
        purchase.packId = packId;
        purchase.credits = credits;
        purchase.amountMinor = amountMinor;
        purchase.currency = currency;
        purchase.status = PurchaseStatus.PENDING;
        purchase.createdAt = Instant.now();
        return purchase;
    }

    public void attachSession(String sessionId) {
        stripeSessionId = sessionId;
    }

    public boolean matches(long paidAmount, String paidCurrency) {
        return amountMinor == paidAmount && currency.equalsIgnoreCase(paidCurrency);
    }

    public void close(PurchaseStatus finalStatus) {
        status = finalStatus;
        completedAt = Instant.now();
    }

    public enum PurchaseStatus {
        PENDING,
        PAID,
        EXPIRED,
        NEEDS_ATTENTION
    }
}
