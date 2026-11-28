package com.airesearch.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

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

            @DecimalMin("0.0") @DecimalMax("1.0") double similarityThreshold,

            @Min(1) int searchesPerMinute) {}

    public record Context(
            @Min(100) int evidenceTokens,

            @Min(0) int historyTokens) {}

    public record Verification(@DecimalMin("0.0") @DecimalMax("1.0") double threshold) {}
}
