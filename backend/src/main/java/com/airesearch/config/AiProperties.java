package com.airesearch.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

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
