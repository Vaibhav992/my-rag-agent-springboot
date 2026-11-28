package com.airesearch.dto;

public record TokenResponse(String accessToken, long expiresInSeconds, UserResponse user) {}
