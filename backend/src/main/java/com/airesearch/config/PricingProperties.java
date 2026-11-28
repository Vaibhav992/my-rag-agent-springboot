package com.airesearch.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.pricing")
public record PricingProperties(
        @NotNull @Positive BigDecimal creditValueUsd,

        @NotNull @DecimalMin("1.0") BigDecimal markup,

        @NotEmpty List<@Valid ModelRate> models) {

    public record ModelRate(
            @NotBlank String name,

            @NotNull BigDecimal inputUsdPerMillion,

            @NotNull BigDecimal outputUsdPerMillion) {}
}
