package com.airesearch.controller;

import com.airesearch.dto.AuthDtos.ChangePasswordRequest;
import com.airesearch.dto.AuthDtos.EmailAddressRequest;
import com.airesearch.dto.AuthDtos.LoginRequest;
import com.airesearch.dto.AuthDtos.RegisterRequest;
import com.airesearch.dto.AuthDtos.ResetPasswordRequest;
import com.airesearch.dto.AuthDtos.SessionTokens;
import com.airesearch.dto.AuthDtos.TokenRequest;
import com.airesearch.dto.AuthDtos.TokenResponse;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.security.CurrentUserId;
import com.airesearch.security.RefreshCookies;
import com.airesearch.service.AuthService;
import com.airesearch.service.SessionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final SessionService sessionService;
    private final RefreshCookies refreshCookies;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
    }

    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verifyEmail(@Valid @RequestBody TokenRequest request) {
        authService.verifyEmail(request.token());
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void resendVerification(@Valid @RequestBody EmailAddressRequest request) {
        authService.resendVerification(request.email());
    }

    @PostMapping("/login")
    ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return withRefreshCookie(authService.login(request));
    }

    @PostMapping("/admin/login")
    ResponseEntity<TokenResponse> adminLogin(@Valid @RequestBody LoginRequest request) {
        return withRefreshCookie(authService.adminLogin(request));
    }

    @PostMapping("/refresh")
    ResponseEntity<TokenResponse> refresh(
            @CookieValue(name = RefreshCookies.NAME, required = false) String refreshToken) {
        if (refreshToken == null) {
            throw new ApplicationException(ErrorCode.UNAUTHORIZED, "Sign in again");
        }
        return withRefreshCookie(sessionService.rotate(refreshToken));
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(@CookieValue(name = RefreshCookies.NAME, required = false) String refreshToken) {
        if (refreshToken != null) {
            sessionService.end(refreshToken);
        }
        return signedOut();
    }

    @PostMapping("/logout-all")
    ResponseEntity<Void> logoutAll(@CurrentUserId UUID userId) {
        sessionService.signOutEverywhere(userId);
        return signedOut();
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void forgotPassword(@Valid @RequestBody EmailAddressRequest request) {
        authService.forgotPassword(request.email());
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
    }

    @PostMapping("/change-password")
    ResponseEntity<Void> changePassword(@CurrentUserId UUID userId, @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(userId, request);
        return signedOut();
    }

    private ResponseEntity<TokenResponse> withRefreshCookie(SessionTokens tokens) {
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        refreshCookies.create(tokens.refreshToken()).toString())
                .body(tokens.response());
    }

    private ResponseEntity<Void> signedOut() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookies.clear().toString())
                .build();
    }
}
