package com.airesearch.repository;

import com.airesearch.entity.CreditPurchase;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CreditPurchaseRepository extends JpaRepository<CreditPurchase, UUID> {

    List<CreditPurchase> findTop50ByUserIdOrderByCreatedAtDesc(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM CreditPurchase p WHERE p.stripeSessionId = :sessionId")
    Optional<CreditPurchase> lockBySessionId(String sessionId);
}
