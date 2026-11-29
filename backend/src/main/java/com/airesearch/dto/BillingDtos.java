package com.airesearch.dto;

import com.airesearch.entity.ApiKeySecret;
import com.airesearch.entity.ApiKeySecret.ApiProvider;
import com.airesearch.entity.CreditLedgerEntry;
import com.airesearch.entity.CreditLedgerEntry.LedgerEntryType;
import com.airesearch.entity.CreditPurchase;
import com.airesearch.entity.CreditPurchase.PurchaseStatus;
import com.airesearch.entity.ProviderUsage.KeySource;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;

public final class BillingDtos {

    private BillingDtos() {}

    public record CreditBalanceResponse(long available, long reserved) {}

    public record LedgerEntryResponse(
            LedgerEntryType type,
            long amount,
            long balanceAfter,
            String operationId,
            String description,
            Instant createdAt) {

        public static LedgerEntryResponse from(CreditLedgerEntry entry) {
            return new LedgerEntryResponse(
                    entry.getType(),
                    entry.getAmount(),
                    entry.getBalanceAfter(),
                    entry.getOperationId(),
                    entry.getDescription(),
                    entry.getCreatedAt());
        }
    }

    public record GrantCreditsRequest(
            @NotNull UUID requestId,

            @Min(1) @Max(1_000_000) long amount,

            @NotBlank @Size(max = 200) String reason) {}

    public record CreditPackResponse(String id, String name, long credits, long amountMinor, String currency) {}

    public record CheckoutRequest(@NotBlank @Size(max = 40) String packId) {}

    public record CheckoutSession(String sessionId, URI url) {}

    public record CheckoutResponse(UUID purchaseId, URI checkoutUrl) {}

    public record PurchaseResponse(
            UUID id,
            String packId,
            long credits,
            long amountMinor,
            String currency,
            PurchaseStatus status,
            Instant createdAt,
            Instant completedAt) {

        public static PurchaseResponse from(CreditPurchase purchase) {
            return new PurchaseResponse(
                    purchase.getId(),
                    purchase.getPackId(),
                    purchase.getCredits(),
                    purchase.getAmountMinor(),
                    purchase.getCurrency(),
                    purchase.getStatus(),
                    purchase.getCreatedAt(),
                    purchase.getCompletedAt());
        }
    }

    public record MeteredOperation(
            UUID userId,
            String operationId,
            String model,
            KeySource keySource,
            TokenUsage estimate) {

        public boolean usesPlatformKey() {
            return keySource == KeySource.PLATFORM;
        }
    }

    public record TokenUsage(long inputTokens, long outputTokens) {

        public static final TokenUsage NONE = new TokenUsage(0, 0);

        public TokenUsage {
            if (inputTokens < 0 || outputTokens < 0) {
                throw new IllegalArgumentException("Token counts cannot be negative");
            }
        }

        public long total() {
            return inputTokens + outputTokens;
        }
    }

    public record ProviderKey(String apiKey, KeySource source) {

        @Override
        public String toString() {
            return "ProviderKey[source=" + source + "]";
        }
    }

    public record ApiKeyResponse(ApiProvider provider, String lastFour, Instant createdAt, Instant updatedAt) {

        public static ApiKeyResponse from(ApiKeySecret apiKey) {
            return new ApiKeyResponse(
                    apiKey.getProvider(),
                    apiKey.getLastFour(),
                    apiKey.getCreatedAt(),
                    apiKey.getUpdatedAt());
        }
    }

    public record SaveApiKeyRequest(
            @NotBlank @Size(min = 16, max = 512) @Pattern(regexp = "[\\x21-\\x7E]+") String apiKey) {

        @Override
        public String toString() {
            return "SaveApiKeyRequest[apiKey=hidden]";
        }
    }
}
