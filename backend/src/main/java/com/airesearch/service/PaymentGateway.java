package com.airesearch.service;

import com.airesearch.dto.CheckoutSession;
import com.airesearch.entity.CreditPurchase;

public interface PaymentGateway {

    CheckoutSession createCheckout(CreditPurchase purchase, String productName, String customerEmail);
}
