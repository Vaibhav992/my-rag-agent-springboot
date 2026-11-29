package com.airesearch.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

public final class AiSettings {

    private AiSettings() {}

    @Validated
    @ConfigurationProperties("app.ai")
    public record AiProperties(
            @NotNull @Valid DeepSeek deepseek,

            @NotNull @Valid Cohere cohere) {

        public record DeepSeek(
                String apiKey,

                @NotBlank String baseUrl,

                @NotBlank String model,

                @Min(1) int maxOutputTokens) {

            @Override
            public String toString() {
                return "DeepSeek[model=" + model + "]";
            }
        }

        public record Cohere(
                String apiKey,

                @NotBlank String baseUrl,

                @NotBlank String documentModel,

                @NotBlank String queryModel,

                @Min(1) int dimensions) {

            @Override
            public String toString() {
                return "Cohere[documentModel=" + documentModel + "]";
            }
        }
    }

    @Validated
    @ConfigurationProperties("app.rag")
    public record RagProperties(
            @NotNull @Valid Ingestion ingestion,

            @NotNull @Valid Retrieval retrieval,

            @NotNull @Valid Context context,

            @NotNull @Valid Verification verification) {

        public record Ingestion(
                @Min(1) int pagesPerWindow,

                @Min(50) int chunkTokens,

                @Min(1) int maxPages) {}

        public record Retrieval(
                @Min(1) int topK,

                @Min(1) int candidates,

                @DecimalMin("0.0") @DecimalMax("1.0") double similarityThreshold,

                @Min(1) int searchesPerMinute) {}

        public record Context(
                @Min(100) int evidenceTokens,

                @Min(0) int historyTokens) {}

        public record Verification(@DecimalMin("0.0") @DecimalMax("1.0") double threshold) {}
    }

    @Validated
    @ConfigurationProperties("app.agent")
    public record AgentProperties(
            @Min(1) int maxToolCalls,

            @Min(1000) long maxInputTokens,

            @Min(100) long maxOutputTokens,

            @NotNull Duration timeout) {}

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

    @Validated
    @ConfigurationProperties("app.usage")
    public record UsageLimitProperties(
            @Min(1) long userDailyTokens,

            @NotNull @Positive BigDecimal platformDailySpendUsd) {}

    @Validated
    @ConfigurationProperties("app.credits")
    public record CreditProperties(
            @Min(0) long signupGrant,

            @NotNull Duration reservationTtl) {}
}
