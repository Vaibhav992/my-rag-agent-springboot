package com.airesearch.service.impl;

import com.airesearch.config.PricingProperties;
import com.airesearch.config.PricingProperties.ModelRate;
import com.airesearch.dto.TokenUsage;
import com.airesearch.service.PricingService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class PricingServiceImpl implements PricingService {

    private static final int COST_SCALE = 8;
    private static final BigDecimal MILLION = BigDecimal.valueOf(1_000_000);

    private final PricingProperties properties;
    private final Map<String, ModelRate> rates;

    public PricingServiceImpl(PricingProperties properties) {
        this.properties = properties;
        this.rates = properties.models().stream()
                .collect(Collectors.toUnmodifiableMap(ModelRate::name, Function.identity()));
    }

    @Override
    public BigDecimal providerCostUsd(String model, TokenUsage usage) {
        ModelRate rate = rates.get(model);
        if (rate == null) {
            throw new IllegalStateException("No price is configured for model " + model);
        }

        BigDecimal input = rate.inputUsdPerMillion().multiply(BigDecimal.valueOf(usage.inputTokens()));
        BigDecimal output = rate.outputUsdPerMillion().multiply(BigDecimal.valueOf(usage.outputTokens()));

        return input.add(output).divide(MILLION, COST_SCALE, RoundingMode.CEILING);
    }

    @Override
    public long credits(BigDecimal providerCostUsd) {
        return providerCostUsd.multiply(properties.markup())
                .divide(properties.creditValueUsd(), 0, RoundingMode.CEILING)
                .longValueExact();
    }
}
