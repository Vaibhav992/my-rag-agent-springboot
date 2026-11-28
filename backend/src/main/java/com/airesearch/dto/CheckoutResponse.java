package com.airesearch.dto;

import java.net.URI;
import java.util.UUID;

public record CheckoutResponse(UUID purchaseId, URI checkoutUrl) {}
