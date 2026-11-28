package com.airesearch.dto;

import com.airesearch.entity.IdentityProvider;

public record OAuthProfile(
        IdentityProvider provider, String providerUserId, String email, boolean emailVerified, String displayName) {}
