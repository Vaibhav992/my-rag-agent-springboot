package com.airesearch.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.billing")
public record BillingProperties(
        String stripeSecretKey,

        String stripeWebhookSecret,

        boolean allowLiveKeys,

        @NotBlank @Pattern(regexp = "[a-z]{3}") String currency,

        @NotEmpty List<@Valid CreditPack> packs) {

    public BillingProperties {
        boolean live = StringUtils.hasText(stripeSecretKey)
                && !stripeSecretKey.startsWith("sk_test_")
                && !stripeSecretKey.startsWith("rk_test_");
        if (live && !allowLiveKeys) {
            throw new IllegalStateException("Only Stripe test keys are accepted unless live keys are allowed");
        }
    }

    public boolean isConfigured() {
        return StringUtils.hasText(stripeSecretKey) && StringUtils.hasText(stripeWebhookSecret);
    }

    public record CreditPack(
            @NotBlank String id,

            @NotBlank String name,

            @Min(1) long credits,

            @Min(50) long amountMinor) {}

    @Override
    public String toString() {
        return "BillingProperties[currency=" + currency + ", configured=" + isConfigured() + "]";
    }
}
