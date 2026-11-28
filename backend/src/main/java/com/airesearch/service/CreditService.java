package com.airesearch.service;

import com.airesearch.dto.CreditBalanceResponse;
import com.airesearch.dto.GrantCreditsRequest;
import com.airesearch.dto.LedgerEntryResponse;
import com.airesearch.dto.PageResponse;
import java.util.UUID;

public interface CreditService {

    CreditBalanceResponse balance(UUID userId);

    PageResponse<LedgerEntryResponse> history(UUID userId, int page, int size);

    void grantSignupCredits(UUID userId);

    void grantPurchase(UUID userId, UUID purchaseId, long amount);

    CreditBalanceResponse grant(UUID adminId, UUID userId, GrantCreditsRequest request);

    boolean reserve(UUID userId, String operationId, long amount);

    long settle(UUID userId, String operationId, long actualAmount);

    void release(UUID userId, String operationId);

    int releaseOverdueReservations();
}
