package com.airesearch.service.impl;

import com.airesearch.config.BillingProperties;
import com.airesearch.config.BillingProperties.CreditPack;
import com.airesearch.dto.CheckoutResponse;
import com.airesearch.dto.CheckoutSession;
import com.airesearch.dto.CreditPackResponse;
import com.airesearch.dto.PurchaseResponse;
import com.airesearch.dto.event.NotificationRequested;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.CreditPurchase;
import com.airesearch.entity.NotificationType;
import com.airesearch.entity.PurchaseStatus;
import com.airesearch.entity.User;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.mapper.PurchaseMapper;
import com.airesearch.repository.CreditPurchaseRepository;
import com.airesearch.repository.UserRepository;
import com.airesearch.service.AuditService;
import com.airesearch.service.BillingService;
import com.airesearch.service.CreditService;
import com.airesearch.service.OutboxService;
import com.airesearch.service.PaymentGateway;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.net.Webhook;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillingServiceImpl implements BillingService {

    private static final String TARGET = "credit_purchase";

    private final BillingProperties properties;
    private final CreditPurchaseRepository purchaseRepository;
    private final UserRepository users;
    private final PurchaseMapper purchaseMapper;
    private final PaymentGateway gateway;
    private final CreditService credits;
    private final OutboxService outbox;
    private final AuditService audit;
    private final JsonMapper jsonMapper;
    private final TransactionTemplate transactions;

    @Override
    public List<CreditPackResponse> packs() {
        return properties.packs().stream()
                .map(pack -> new CreditPackResponse(
                        pack.id(), pack.name(), pack.credits(), pack.amountMinor(), properties.currency()))
                .toList();
    }

    @Override
    public CheckoutResponse checkout(UUID userId, String packId) {
        requireConfigured();
        CreditPack pack = properties.packs().stream()
                .filter(candidate -> candidate.id().equals(packId))
                .findFirst()
                .orElseThrow(() -> new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "Credit pack not found"));
        User user = users.findById(userId)
                .orElseThrow(() -> new ApplicationException(ErrorCode.UNAUTHORIZED, "Sign in again"));

        CreditPurchase purchase = purchaseRepository.save(CreditPurchase.pending(
                userId, pack.id(), pack.credits(), pack.amountMinor(), properties.currency()));
        CheckoutSession session = gateway.createCheckout(purchase, pack.name(), user.getEmail());

        transactions.executeWithoutResult(status -> purchaseRepository.findById(purchase.getId())
                .ifPresent(saved -> saved.attachSession(session.sessionId())));
        return new CheckoutResponse(purchase.getId(), session.url());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PurchaseResponse> purchases(UUID userId) {
        return purchaseRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(purchaseMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void handleStripeEvent(String payload, String signature) {
        requireConfigured();
        verify(payload, signature);

        JsonNode event = jsonMapper.readTree(payload);
        String type = event.path("type").asString("");
        JsonNode session = event.path("data").path("object");

        switch (type) {
            case "checkout.session.completed", "checkout.session.async_payment_succeeded" -> fulfil(session);
            case "checkout.session.expired", "checkout.session.async_payment_failed" -> expire(session);
            default -> log.debug("Ignoring Stripe event {}", type);
        }
    }

    private void fulfil(JsonNode session) {
        if (!"paid".equals(session.path("payment_status").asString(""))) {
            return;
        }
        purchaseRepository.lockBySessionId(session.path("id").asString(""))
                .filter(purchase -> purchase.getStatus() != PurchaseStatus.PAID)
                .ifPresent(purchase -> grant(purchase, session));
    }

    private void grant(CreditPurchase purchase, JsonNode session) {
        long paid = session.path("amount_total").asLong(-1);
        String currency = session.path("currency").asString("");

        if (!purchase.matches(paid, currency)) {
            log.error("Purchase {} was paid with an unexpected amount or currency", purchase.getId());
            purchase.close(PurchaseStatus.NEEDS_ATTENTION);
            return;
        }
        purchase.close(PurchaseStatus.PAID);
        credits.grantPurchase(purchase.getUserId(), purchase.getId(), purchase.getCredits());
        audit.record(
                AuditAction.CREDITS_PURCHASED,
                purchase.getUserId(),
                TARGET,
                purchase.getId(),
                Map.of("credits", String.valueOf(purchase.getCredits())));
        outbox.append(new NotificationRequested(
                purchase.getUserId(),
                NotificationType.CREDITS_PURCHASED,
                "Credits added",
                purchase.getCredits() + " credits are now in your account.",
                purchase.getId()));
    }

    private void expire(JsonNode session) {
        purchaseRepository.lockBySessionId(session.path("id").asString(""))
                .filter(purchase -> purchase.getStatus() == PurchaseStatus.PENDING)
                .ifPresent(purchase -> purchase.close(PurchaseStatus.EXPIRED));
    }

    private void verify(String payload, String signature) {
        try {
            Webhook.Signature.verifyHeader(
                    payload, signature, properties.stripeWebhookSecret(), Webhook.DEFAULT_TOLERANCE);
        } catch (SignatureVerificationException exception) {
            throw new ApplicationException(ErrorCode.INVALID_TOKEN, "The webhook signature is not valid");
        }
    }

    private void requireConfigured() {
        if (!properties.isConfigured()) {
            throw new ApplicationException(ErrorCode.SERVICE_UNAVAILABLE, "Payments are not set up yet");
        }
    }
}
