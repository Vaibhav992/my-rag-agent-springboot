package com.airesearch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record StartAgentRunRequest(
        @NotBlank @Size(max = 2000) String goal,

        @Size(max = 50) List<@NotNull UUID> documentIds) {}
