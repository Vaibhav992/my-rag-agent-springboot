package com.airesearch.dto;

import com.airesearch.entity.UserStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeStatusRequest(@NotNull UserStatus status) {}
