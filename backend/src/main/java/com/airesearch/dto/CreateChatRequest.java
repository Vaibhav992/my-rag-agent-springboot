package com.airesearch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record CreateChatRequest(
        @NotBlank @Size(max = 150) String title,

        @Size(max = 50) List<@NotNull UUID> documentIds) {}
