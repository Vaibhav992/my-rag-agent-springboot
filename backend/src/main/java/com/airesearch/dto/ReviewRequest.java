package com.airesearch.dto;

import com.airesearch.entity.ReviewLabel;
import jakarta.validation.constraints.NotNull;

public record ReviewRequest(@NotNull ReviewLabel label) {}
