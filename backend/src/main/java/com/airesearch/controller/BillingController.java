package com.airesearch.controller;

import com.airesearch.dto.BillingDtos.CheckoutRequest;
import com.airesearch.dto.BillingDtos.CheckoutResponse;
import com.airesearch.dto.BillingDtos.CreditPackResponse;
import com.airesearch.dto.BillingDtos.PurchaseResponse;
import com.airesearch.security.CurrentUserId;
import com.airesearch.service.BillingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/billing")
@Tag(name = "Billing")
@RequiredArgsConstructor
public class BillingController {

    private final BillingService billingService;

    @GetMapping("/packs")
    List<CreditPackResponse> packs() {
        return billingService.packs();
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    CheckoutResponse checkout(@CurrentUserId UUID userId, @Valid @RequestBody CheckoutRequest request) {
        return billingService.checkout(userId, request.packId());
    }

    @GetMapping("/purchases")
    List<PurchaseResponse> purchases(@CurrentUserId UUID userId) {
        return billingService.purchases(userId);
    }

    @PostMapping("/stripe/webhook")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void stripeWebhook(@RequestBody String payload, @RequestHeader("Stripe-Signature") String signature) {
        billingService.handleStripeEvent(payload, signature);
    }
}
