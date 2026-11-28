package com.airesearch.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record GrantCreditsRequest(
        @NotNull UUID requestId,

        @Min(1) @Max(1_000_000) long amount,

        @NotBlank @Size(max = 200) String reason) {}
