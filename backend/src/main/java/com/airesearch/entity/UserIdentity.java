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
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_identity")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserIdentity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    private IdentityProvider provider;

    private String providerUserId;

    private Instant createdAt;

    public static UserIdentity link(User user, IdentityProvider provider, String providerUserId) {
        UserIdentity identity = new UserIdentity();
        identity.user = user;
        identity.provider = provider;
        identity.providerUserId = providerUserId;
        identity.createdAt = Instant.now();
        return identity;
    }

    public enum IdentityProvider {
        GOOGLE,
        GITHUB
    }
}
