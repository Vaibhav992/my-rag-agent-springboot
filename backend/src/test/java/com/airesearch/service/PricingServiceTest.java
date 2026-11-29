package com.airesearch.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.airesearch.config.AiSettings.PricingProperties;
import com.airesearch.config.AiSettings.PricingProperties.ModelRate;
import com.airesearch.dto.BillingDtos.TokenUsage;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PricingServiceTest {

    private final PricingService pricing = new PricingService(new PricingProperties(
            new BigDecimal("0.001"),
            new BigDecimal("1.5"),
            List.of(new ModelRate("chat", new BigDecimal("0.30"), new BigDecimal("1.20")))));

    @Test
    void pricesInputAndOutputSeparately() {
        BigDecimal cost = pricing.providerCostUsd("chat", new TokenUsage(4_000, 800));

        assertThat(cost).isEqualByComparingTo("0.00216");
    }

    @Test
    void roundsCreditsUpAfterTheMarkup() {
        assertThat(pricing.credits(new BigDecimal("0.00216"))).isEqualTo(4);
        assertThat(pricing.credits(new BigDecimal("0.00000001"))).isEqualTo(1);
        assertThat(pricing.credits(BigDecimal.ZERO)).isZero();
    }

    @Test
    void refusesAModelWithoutAPrice() {
        assertThatThrownBy(() -> pricing.providerCostUsd("unknown", TokenUsage.NONE))
                .hasMessageContaining("unknown");
    }
}
