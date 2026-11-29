package com.airesearch.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "verification_token")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VerificationToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    private TokenPurpose purpose;

    private String tokenHash;

    private Instant expiresAt;

    private Instant consumedAt;

    private Instant createdAt;

    public static VerificationToken issue(User user, TokenPurpose purpose, String tokenHash) {
        VerificationToken token = new VerificationToken();
        token.user = user;
        token.purpose = purpose;
        token.tokenHash = tokenHash;
        token.createdAt = Instant.now();
        token.expiresAt = token.createdAt.plus(purpose.lifetime());
        return token;
    }

    public boolean isUsableFor(TokenPurpose expected) {
        return purpose == expected && consumedAt == null && expiresAt.isAfter(Instant.now());
    }

    public void consume() {
        consumedAt = Instant.now();
    }

    public enum TokenPurpose {
        EMAIL_VERIFICATION(Duration.ofHours(24)),
        PASSWORD_RESET(Duration.ofMinutes(30));

        private final Duration lifetime;

        TokenPurpose(Duration lifetime) {
            this.lifetime = lifetime;
        }

        public Duration lifetime() {
            return lifetime;
        }
    }
}
