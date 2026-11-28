package com.airesearch.service;

import com.airesearch.dto.ChangePasswordRequest;
import com.airesearch.dto.LoginRequest;
import com.airesearch.dto.RegisterRequest;
import com.airesearch.dto.ResetPasswordRequest;
import com.airesearch.dto.SessionTokens;
import java.util.UUID;

public interface AuthService {

    void register(RegisterRequest request);

    void verifyEmail(String token);

    void resendVerification(String email);

    SessionTokens login(LoginRequest request);

    void forgotPassword(String email);

    void resetPassword(ResetPasswordRequest request);

    void changePassword(UUID userId, ChangePasswordRequest request);
}
