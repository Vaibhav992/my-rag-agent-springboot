package com.airesearch.repository;

import com.airesearch.entity.CreditReservation;
import com.airesearch.entity.CreditReservation.ReservationStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CreditReservationRepository extends JpaRepository<CreditReservation, UUID> {

    Optional<CreditReservation> findByUserIdAndOperationId(UUID userId, String operationId);

    List<CreditReservation> findTop100ByStatusAndExpiresAtBeforeOrderByExpiresAt(
            ReservationStatus status, Instant now);

    @Query("""
            SELECT COALESCE(SUM(r.amount), 0) FROM CreditReservation r
            WHERE r.userId = :userId AND r.status = com.airesearch.entity.CreditReservation.ReservationStatus.HELD
            """)
    long sumHeld(UUID userId);
}
