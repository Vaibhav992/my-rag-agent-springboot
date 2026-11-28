package com.airesearch.service;

import com.airesearch.dto.TokenUsage;
import java.math.BigDecimal;

public interface PricingService {

    BigDecimal providerCostUsd(String model, TokenUsage usage);

    long credits(BigDecimal providerCostUsd);
}
