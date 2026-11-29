package com.airesearch.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "credit_reservation")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CreditReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID userId;

    private String operationId;

    private long amount;

    @Enumerated(EnumType.STRING)
    private ReservationStatus status;

    private Instant expiresAt;

    private Instant createdAt;

    private Instant closedAt;

    public static CreditReservation hold(UUID userId, String operationId, long amount, Duration lifetime) {
        CreditReservation reservation = new CreditReservation();
        reservation.userId = userId;
        reservation.operationId = operationId;
        reservation.amount = amount;
        reservation.status = ReservationStatus.HELD;
        reservation.createdAt = Instant.now();
        reservation.expiresAt = reservation.createdAt.plus(lifetime);
        return reservation;
    }

    public boolean isHeld() {
        return status == ReservationStatus.HELD;
    }

    public boolean isOverdue() {
        return isHeld() && expiresAt.isBefore(Instant.now());
    }

    public void close(ReservationStatus finalStatus) {
        status = finalStatus;
        closedAt = Instant.now();
    }

    public enum ReservationStatus {
        HELD,
        SETTLED,
        RELEASED,
        EXPIRED
    }
}
