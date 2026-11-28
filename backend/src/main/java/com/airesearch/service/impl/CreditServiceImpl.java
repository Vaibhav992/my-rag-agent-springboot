package com.airesearch.service.impl;

import com.airesearch.config.CreditProperties;
import com.airesearch.dto.CreditBalanceResponse;
import com.airesearch.dto.GrantCreditsRequest;
import com.airesearch.dto.LedgerEntryResponse;
import com.airesearch.dto.PageResponse;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.CreditAccount;
import com.airesearch.entity.CreditLedgerEntry;
import com.airesearch.entity.CreditReservation;
import com.airesearch.entity.LedgerEntryType;
import com.airesearch.entity.ReservationStatus;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.mapper.CreditMapper;
import com.airesearch.repository.CreditAccountRepository;
import com.airesearch.repository.CreditLedgerRepository;
import com.airesearch.repository.CreditReservationRepository;
import com.airesearch.repository.UserRepository;
import com.airesearch.service.AuditService;
import com.airesearch.service.CreditService;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class CreditServiceImpl implements CreditService {

    private static final String SIGNUP_OPERATION = "signup";

    private final CreditAccountRepository accounts;
    private final CreditLedgerRepository ledger;
    private final CreditReservationRepository reservations;
    private final UserRepository users;
    private final CreditMapper creditMapper;
    private final AuditService audit;
    private final CreditProperties properties;
    private final TransactionTemplate transactions;

    @Override
    @Transactional(readOnly = true)
    public CreditBalanceResponse balance(UUID userId) {
        long available = accounts.findById(userId)
                .map(CreditAccount::getBalance)
                .orElse(0L);

        return new CreditBalanceResponse(available, reservations.sumHeld(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<LedgerEntryResponse> history(UUID userId, int page, int size) {
        var newestFirst = PageRequest.of(page, size, Sort.by("createdAt").descending());

        return PageResponse.from(ledger.findByUserId(userId, newestFirst).map(creditMapper::toResponse));
    }

    @Override
    @Transactional
    public void grantSignupCredits(UUID userId) {
        if (properties.signupGrant() > 0) {
            addOnce(userId, SIGNUP_OPERATION, properties.signupGrant(), "Welcome credits");
        }
    }

    @Override
    @Transactional
    public void grantPurchase(UUID userId, UUID purchaseId, long amount) {
        addOnce(userId, "purchase:" + purchaseId, amount, "Purchased credits");
    }

    @Override
    @Transactional
    public CreditBalanceResponse grant(UUID adminId, UUID userId, GrantCreditsRequest request) {
        if (!users.existsById(userId)) {
            throw new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "User not found");
        }

        String operationId = "grant:" + request.requestId();
        if (addOnce(userId, operationId, request.amount(), request.reason().strip())) {
            var details = Map.of("amount", String.valueOf(request.amount()), "reason", request.reason().strip());
            audit.record(AuditAction.CREDITS_GRANTED, adminId, "user", userId, details);
        }

        return balance(userId);
    }

    @Override
    @Transactional
    public boolean reserve(UUID userId, String operationId, long amount) {
        CreditAccount account = lockAccount(userId);
        var existing = reservations.findByUserIdAndOperationId(userId, operationId);

        if (existing.isPresent()) {
            if (existing.get().isHeld()) {
                return false;
            }
            throw new ApplicationException(ErrorCode.CONFLICT, "This operation has already finished");
        }
        if (!account.canAfford(amount)) {
            throw new ApplicationException(ErrorCode.INSUFFICIENT_CREDITS, "Not enough credits");
        }

        account.debit(amount);
        reservations.save(CreditReservation.hold(userId, operationId, amount, properties.reservationTtl()));
        write(account, LedgerEntryType.RESERVE, -amount, operationId, "Held for work in progress");
        return true;
    }

    @Override
    @Transactional
    public long settle(UUID userId, String operationId, long actualAmount) {
        CreditAccount account = lockAccount(userId);
        CreditReservation reservation = findReservation(userId, operationId);

        return switch (reservation.getStatus()) {
            case HELD -> settleHeld(account, reservation, actualAmount);
            case EXPIRED -> {
                reservation.close(ReservationStatus.SETTLED);
                yield chargeUpToBalance(account, operationId, actualAmount);
            }
            case SETTLED -> 0;
            case RELEASED -> throw new ApplicationException(ErrorCode.CONFLICT, "This operation was already released");
        };
    }

    @Override
    @Transactional
    public void release(UUID userId, String operationId) {
        CreditAccount account = lockAccount(userId);
        CreditReservation reservation = findReservation(userId, operationId);

        if (reservation.isHeld()) {
            refund(account, reservation, ReservationStatus.RELEASED, "Released without charge");
        }
    }

    @Override
    public int releaseOverdueReservations() {
        var overdue = reservations.findTop100ByStatusAndExpiresAtBeforeOrderByExpiresAt(
                ReservationStatus.HELD, Instant.now());

        overdue.forEach(candidate -> transactions.executeWithoutResult(
                status -> expire(candidate.getUserId(), candidate.getOperationId())));

        return overdue.size();
    }

    private void expire(UUID userId, String operationId) {
        CreditAccount account = lockAccount(userId);
        CreditReservation reservation = findReservation(userId, operationId);

        if (reservation.isOverdue()) {
            refund(account, reservation, ReservationStatus.EXPIRED, "Reservation expired");
        }
    }

    private long settleHeld(CreditAccount account, CreditReservation reservation, long actualAmount) {
        reservation.close(ReservationStatus.SETTLED);
        long held = reservation.getAmount();
        String operationId = reservation.getOperationId();

        if (actualAmount < held) {
            long unused = held - actualAmount;
            account.credit(unused);
            write(account, LedgerEntryType.REFUND, unused, operationId, "Unused reservation");
            return actualAmount;
        }
        return held + chargeUpToBalance(account, operationId, actualAmount - held);
    }

    private long chargeUpToBalance(CreditAccount account, String operationId, long amount) {
        long charge = Math.min(amount, account.getBalance());
        if (charge > 0) {
            account.debit(charge);
            write(account, LedgerEntryType.EXTRA_CHARGE, -charge, operationId, "Usage above the reservation");
        }
        return charge;
    }

    private void refund(
            CreditAccount account, CreditReservation reservation, ReservationStatus finalStatus, String reason) {
        reservation.close(finalStatus);
        account.credit(reservation.getAmount());
        write(account, LedgerEntryType.REFUND, reservation.getAmount(), reservation.getOperationId(), reason);
    }

    private boolean addOnce(UUID userId, String operationId, long amount, String description) {
        CreditAccount account = lockAccount(userId);
        if (ledger.existsByUserIdAndOperationIdAndType(userId, operationId, LedgerEntryType.GRANT)) {
            return false;
        }

        account.credit(amount);
        write(account, LedgerEntryType.GRANT, amount, operationId, description);
        return true;
    }

    private CreditAccount lockAccount(UUID userId) {
        accounts.createIfMissing(userId);

        return accounts.lock(userId)
                .orElseThrow(() -> new IllegalStateException("Credit account missing for " + userId));
    }

    private CreditReservation findReservation(UUID userId, String operationId) {
        return reservations.findByUserIdAndOperationId(userId, operationId)
                .orElseThrow(() -> new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "Reservation not found"));
    }

    private void write(
            CreditAccount account, LedgerEntryType type, long amount, String operationId, String description) {
        ledger.save(CreditLedgerEntry.record(account, type, amount, operationId, description));
    }
}
