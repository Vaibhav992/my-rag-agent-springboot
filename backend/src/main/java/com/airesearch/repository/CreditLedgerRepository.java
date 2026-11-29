package com.airesearch.repository;

import com.airesearch.entity.CreditLedgerEntry;
import com.airesearch.entity.CreditLedgerEntry.LedgerEntryType;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditLedgerRepository extends JpaRepository<CreditLedgerEntry, UUID> {

    boolean existsByUserIdAndOperationIdAndType(UUID userId, String operationId, LedgerEntryType type);

    Page<CreditLedgerEntry> findByUserId(UUID userId, Pageable pageable);
}
