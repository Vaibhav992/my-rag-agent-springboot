package com.airesearch.dto;

import com.airesearch.entity.User;
import com.airesearch.entity.User.UserRole;
import com.airesearch.entity.User.UserStatus;
import com.airesearch.entity.UserIdentity.IdentityProvider;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(

            @NotBlank @Email @Size(max = 254) String email,

            @NotBlank @Size(min = 10, max = 72) String password,

            @NotBlank @Size(max = 100) String displayName) {}

    public record LoginRequest(

            @NotBlank @Size(max = 254) String email,

            @NotBlank @Size(max = 72) String password) {}

    public record TokenRequest(
            @NotBlank @Size(max = 100) String token) {}

    public record EmailAddressRequest(
            @NotBlank @Email @Size(max = 254) String email) {}

    public record ResetPasswordRequest(

            @NotBlank @Size(max = 100) String token,

            @NotBlank @Size(min = 10, max = 72) String newPassword) {}

    public record ChangePasswordRequest(

            @NotBlank @Size(max = 72) String currentPassword,

            @NotBlank @Size(min = 10, max = 72) String newPassword) {}

    public record TokenResponse(String accessToken, long expiresInSeconds, UserResponse user) {}

    public record SessionTokens(TokenResponse response, String refreshToken) {}

    public record OAuthProfile(
            IdentityProvider provider, String providerUserId, String email, boolean emailVerified,
            String displayName) {}

    public record UserResponse(
            UUID id,
            String email,
            String displayName,
            UserRole role,
            UserStatus status,
            boolean emailVerified,
            Instant createdAt) {

        public static UserResponse from(User user) {
            return new UserResponse(
                    user.getId(),
                    user.getEmail(),
                    user.getDisplayName(),
                    user.getRole(),
                    user.getStatus(),
                    user.isEmailVerified(),
                    user.getCreatedAt());
        }
    }
}
