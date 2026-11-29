package com.airesearch.repository;

import com.airesearch.entity.VerificationToken;
import com.airesearch.entity.VerificationToken.TokenPurpose;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<VerificationToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("""
            UPDATE VerificationToken t SET t.consumedAt = :now
            WHERE t.user.id = :userId AND t.purpose = :purpose AND t.consumedAt IS NULL
            """)
    void consumeOutstanding(UUID userId, TokenPurpose purpose, Instant now);
}
