package com.airesearch.service.impl;

import com.airesearch.config.SecurityProperties;
import com.airesearch.dto.ChangePasswordRequest;
import com.airesearch.dto.LoginRequest;
import com.airesearch.dto.RegisterRequest;
import com.airesearch.dto.ResetPasswordRequest;
import com.airesearch.dto.SessionTokens;
import com.airesearch.dto.event.EmailRequested;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.TokenPurpose;
import com.airesearch.entity.User;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.repository.UserRepository;
import com.airesearch.service.AuditService;
import com.airesearch.service.AuthService;
import com.airesearch.service.OutboxService;
import com.airesearch.service.PasswordService;
import com.airesearch.service.SessionService;
import com.airesearch.service.UserOnboardingService;
import com.airesearch.service.VerificationTokenService;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository users;
    private final PasswordService passwords;
    private final VerificationTokenService verificationTokens;
    private final UserOnboardingService onboarding;
    private final SessionService sessions;
    private final OutboxService outbox;
    private final AuditService audit;
    private final SecurityProperties properties;

    @Override
    @Transactional
    public void register(RegisterRequest request) {
        String email = normalize(request.email());
        String passwordHash = passwords.encode(request.password());

        if (users.findByEmail(email).isPresent()) {
            return;
        }

        String displayName = request.displayName().strip();
        User user = users.save(User.register(email, passwordHash, displayName));

        requestEmail(user, TokenPurpose.EMAIL_VERIFICATION);
        audit.record(AuditAction.USER_REGISTERED, user.getId());
    }

    @Override
    @Transactional
    public void verifyEmail(String token) {
        User user = verificationTokens.consume(token, TokenPurpose.EMAIL_VERIFICATION);

        onboarding.confirmEmail(user);
    }

    @Override
    @Transactional
    public void resendVerification(String email) {
        users.findByEmail(normalize(email))
                .filter(user -> !user.isEmailVerified())
                .ifPresent(user -> requestEmail(user, TokenPurpose.EMAIL_VERIFICATION));
    }

    @Override
    @Transactional(noRollbackFor = ApplicationException.class)
    public SessionTokens login(LoginRequest request) {
        User user = users.findByEmail(normalize(request.email())).orElse(null);
        boolean passwordMatches = passwords.matches(request.password(), user);

        if (user == null || user.isLocked()) {
            throw invalidCredentials();
        }
        if (!passwordMatches) {
            recordFailedLogin(user);
            throw invalidCredentials();
        }
        requireUsableAccount(user);

        user.recordSuccessfulLogin();
        onboarding.confirmEmail(user);
        audit.record(AuditAction.LOGIN_SUCCEEDED, user.getId());

        return sessions.start(user);
    }

    @Override
    @Transactional
    public void forgotPassword(String email) {
        users.findByEmail(normalize(email))
                .filter(User::isActive)
                .ifPresent(user -> requestEmail(user, TokenPurpose.PASSWORD_RESET));
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String passwordHash = passwords.encode(request.newPassword());
        User user = verificationTokens.consume(request.token(), TokenPurpose.PASSWORD_RESET);

        user.changePassword(passwordHash);
        onboarding.confirmEmail(user);
        sessions.revokeAll(user.getId());
        audit.record(AuditAction.PASSWORD_RESET, user.getId());
    }

    @Override
    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = users.findById(userId)
                .orElseThrow(() -> new ApplicationException(ErrorCode.UNAUTHORIZED, "Sign in again"));

        if (!passwords.matches(request.currentPassword(), user)) {
            throw new ApplicationException(ErrorCode.BUSINESS_RULE_VIOLATED, "The current password is incorrect");
        }

        user.changePassword(passwords.encode(request.newPassword()));
        sessions.revokeAll(userId);
        audit.record(AuditAction.PASSWORD_CHANGED, userId);
    }

    private void requireUsableAccount(User user) {
        if (!user.isActive()) {
            throw new ApplicationException(ErrorCode.ACCOUNT_DISABLED, "This account is disabled");
        }
        if (!user.isEmailVerified()) {
            throw new ApplicationException(ErrorCode.EMAIL_NOT_VERIFIED, "Verify your email before signing in");
        }
    }

    private void recordFailedLogin(User user) {
        audit.record(AuditAction.LOGIN_FAILED, user.getId());

        boolean nowLocked = user.recordFailedLogin(properties.maxFailedLogins(), properties.lockDuration());
        if (nowLocked) {
            audit.record(AuditAction.ACCOUNT_LOCKED, user.getId());
        }
    }

    private void requestEmail(User user, TokenPurpose purpose) {
        outbox.append(new EmailRequested(user.getId(), purpose));
    }

    private String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private ApplicationException invalidCredentials() {
        return new ApplicationException(ErrorCode.INVALID_CREDENTIALS, "Email or password is incorrect");
    }
}
