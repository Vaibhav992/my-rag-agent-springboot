package com.airesearch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CheckoutRequest(@NotBlank @Size(max = 40) String packId) {}
