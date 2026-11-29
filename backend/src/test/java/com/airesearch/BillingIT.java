package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.airesearch.dto.BillingDtos.CheckoutRequest;
import com.airesearch.dto.BillingDtos.CheckoutSession;
import com.airesearch.service.CreditService;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

class BillingIT extends IntegrationTest {

    private static final String SECRET = "whsec_test_secret_for_signatures";

    @Autowired
    private CreditService credits;

    @Test
    void addsCreditsOnceWhenStripeConfirmsThePayment() throws Exception {
        Session user = newUser();
        String sessionId = checkout(user);
        assertThat(credits.balance(user.userId()).available()).isEqualTo(100);
        String event = completed(sessionId, 500);

        deliver(event, sign(event)).expectStatus().isNoContent();
        deliver(event, sign(event)).expectStatus().isNoContent();

        assertThat(credits.balance(user.userId()).available()).isEqualTo(5_100);
    }

    @Test
    void rejectsAForgedWebhook() throws Exception {
        Session user = newUser();
        String event = completed(checkout(user), 500);

        deliver(event, "t=" + Instant.now().getEpochSecond() + ",v1=deadbeef")
                .expectStatus()
                .isBadRequest();

        assertThat(credits.balance(user.userId()).available()).isEqualTo(100);
    }

    @Test
    void holdsBackAPaymentWithTheWrongAmount() throws Exception {
        Session user = newUser();
        String sessionId = checkout(user);
        String event = completed(sessionId, 1);

        deliver(event, sign(event)).expectStatus().isNoContent();

        assertThat(credits.balance(user.userId()).available()).isEqualTo(100);
        assertThat(jdbcClient.sql("SELECT status FROM credit_purchase WHERE stripe_session_id = :id")
                .param("id", sessionId)
                .query(String.class)
                .single()).isEqualTo("NEEDS_ATTENTION");
    }

    private String checkout(Session user) {
        String sessionId = "cs_test_" + UUID.randomUUID();
        when(paymentGateway.createCheckout(any(), any(), any()))
                .thenReturn(new CheckoutSession(sessionId, URI.create("https://checkout.stripe.test/" + sessionId)));
        send(user, "/api/v1/billing/checkout", new CheckoutRequest("starter"))
                .expectStatus()
                .isCreated();
        return sessionId;
    }

    private RestTestClient.ResponseSpec deliver(String event, String signature) {
        return client.post()
                .uri("/api/v1/billing/stripe/webhook")
                .header("Stripe-Signature", signature)
                .header("Content-Type", "application/json")
                .body(event)
                .exchange();
    }

    private String completed(String sessionId, long amount) {
        return """
                {"id":"evt_1","object":"event","type":"checkout.session.completed",
                 "data":{"object":{"id":"%s","payment_status":"paid","amount_total":%d,"currency":"usd"}}}
                """.formatted(sessionId, amount);
    }

    private String sign(String payload) throws GeneralSecurityException {
        long timestamp = Instant.now().getEpochSecond();
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] signature = mac.doFinal((timestamp + "." + payload).getBytes(StandardCharsets.UTF_8));
        return "t=" + timestamp + ",v1=" + HexFormat.of().formatHex(signature);
    }
}
