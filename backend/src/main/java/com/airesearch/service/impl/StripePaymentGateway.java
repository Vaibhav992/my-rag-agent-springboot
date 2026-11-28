package com.airesearch.service.impl;

import com.airesearch.config.AppProperties;
import com.airesearch.config.BillingProperties;
import com.airesearch.dto.CheckoutSession;
import com.airesearch.entity.CreditPurchase;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.service.PaymentGateway;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.net.RequestOptions;
import com.stripe.param.checkout.SessionCreateParams;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StripePaymentGateway implements PaymentGateway {

    private final BillingProperties properties;
    private final AppProperties appProperties;

    @Override
    public CheckoutSession createCheckout(CreditPurchase purchase, String productName, String customerEmail) {
        var price = SessionCreateParams.LineItem.PriceData.builder()
                .setCurrency(purchase.getCurrency())
                .setUnitAmount(purchase.getAmountMinor())
                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                        .setName(productName)
                        .build())
                .build();
        var params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(appProperties.frontendUrl() + "/billing/success")
                .setCancelUrl(appProperties.frontendUrl() + "/billing/cancelled")
                .setClientReferenceId(purchase.getId().toString())
                .setCustomerEmail(customerEmail)
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(price)
                        .build())
                .build();
        var options = RequestOptions.builder()
                .setIdempotencyKey("purchase-" + purchase.getId())
                .build();

        try {
            var session = new StripeClient(properties.stripeSecretKey())
                    .v1()
                    .checkout()
                    .sessions()
                    .create(params, options);
            return new CheckoutSession(session.getId(), URI.create(session.getUrl()));
        } catch (StripeException exception) {
            log.warn("Stripe checkout failed with code {}", exception.getCode());
            throw new ApplicationException(ErrorCode.PROVIDER_ERROR, "Checkout is not available right now");
        }
    }
}
