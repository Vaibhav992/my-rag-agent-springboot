package com.airesearch.entity;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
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
@Table(name = "api_key_secret")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApiKeySecret {

    @Id
    private UUID id;

    private UUID userId;

    @Enumerated(EnumType.STRING)
    private ApiProvider provider;

    @Embedded
    private EncryptedSecret secret;

    private String lastFour;

    private Instant createdAt;

    private Instant updatedAt;

    public static ApiKeySecret create(UUID userId, ApiProvider provider) {
        ApiKeySecret apiKey = new ApiKeySecret();
        apiKey.id = UUID.randomUUID();
        apiKey.userId = userId;
        apiKey.provider = provider;
        apiKey.createdAt = Instant.now();
        return apiKey;
    }

    public String encryptionContext() {
        return String.join("|", userId.toString(), provider.name(), id.toString());
    }

    public void replaceSecret(EncryptedSecret newSecret, String newLastFour) {
        secret = newSecret;
        lastFour = newLastFour;
        updatedAt = Instant.now();
    }

    public void rewrap(EncryptedSecret rewrapped) {
        secret = rewrapped;
    }

    public enum ApiProvider {
        DEEPSEEK,
        COHERE
    }

    @Embeddable
    public record EncryptedSecret(
            byte[] ciphertext,
            byte[] nonce,
            byte[] wrappedKey,
            byte[] wrappedKeyNonce,
            int keyVersion) {}
}
