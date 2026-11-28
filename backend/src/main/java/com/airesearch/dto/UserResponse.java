package com.airesearch.dto;

import com.airesearch.entity.UserRole;
import com.airesearch.entity.UserStatus;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String displayName,
        UserRole role,
        UserStatus status,
        boolean emailVerified,
        Instant createdAt) {}
