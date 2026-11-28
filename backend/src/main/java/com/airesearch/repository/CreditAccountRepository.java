package com.airesearch.repository;

import com.airesearch.entity.CreditAccount;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

public interface CreditAccountRepository extends JpaRepository<CreditAccount, UUID> {

    @Modifying
    @NativeQuery("INSERT INTO credit_account (user_id, balance) VALUES (:userId, 0) ON CONFLICT DO NOTHING")
    void createIfMissing(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM CreditAccount a WHERE a.userId = :userId")
    Optional<CreditAccount> lock(UUID userId);
}
