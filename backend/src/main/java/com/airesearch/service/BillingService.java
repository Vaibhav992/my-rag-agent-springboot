package com.airesearch.service;

import com.airesearch.dto.CheckoutResponse;
import com.airesearch.dto.CreditPackResponse;
import com.airesearch.dto.PurchaseResponse;
import java.util.List;
import java.util.UUID;

public interface BillingService {

    List<CreditPackResponse> packs();

    CheckoutResponse checkout(UUID userId, String packId);

    List<PurchaseResponse> purchases(UUID userId);

    void handleStripeEvent(String payload, String signature);
}
