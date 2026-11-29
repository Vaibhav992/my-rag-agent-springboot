package com.airesearch.service;

import com.airesearch.config.SecuritySettings.SecurityProperties;
import com.airesearch.dto.AuthDtos.ChangePasswordRequest;
import com.airesearch.dto.AuthDtos.LoginRequest;
import com.airesearch.dto.AuthDtos.RegisterRequest;
import com.airesearch.dto.AuthDtos.ResetPasswordRequest;
import com.airesearch.dto.AuthDtos.SessionTokens;
import com.airesearch.dto.event.Events.EmailRequested;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.User;
import com.airesearch.entity.User.UserRole;
import com.airesearch.entity.VerificationToken.TokenPurpose;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.repository.UserRepository;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository users;
    private final PasswordService passwords;
    private final VerificationTokenService verificationTokens;
    private final UserOnboardingService onboarding;
    private final SessionService sessions;
    private final OutboxService outbox;
    private final AuditService audit;
    private final SecurityProperties properties;

    @Transactional
    public void register(RegisterRequest request) {
        String email = normalize(request.email());
        if (users.findByEmail(email).isPresent()) {
            throw new ApplicationException(
                    ErrorCode.EMAIL_ALREADY_REGISTERED, "An account with this email already exists");
        }

        String passwordHash = passwords.encode(request.password());
        String displayName = request.displayName().strip();
        User user = users.save(User.register(email, passwordHash, displayName));

        requestEmail(user, TokenPurpose.EMAIL_VERIFICATION);
        audit.record(AuditAction.USER_REGISTERED, user.getId());
    }

    @Transactional
    public void verifyEmail(String token) {
        User user = verificationTokens.consume(token, TokenPurpose.EMAIL_VERIFICATION);

        onboarding.confirmEmail(user);
    }

    @Transactional
    public void resendVerification(String email) {
        users.findByEmail(normalize(email))
                .filter(user -> !user.isEmailVerified())
                .ifPresent(user -> requestEmail(user, TokenPurpose.EMAIL_VERIFICATION));
    }

    @Transactional(noRollbackFor = ApplicationException.class)
    public SessionTokens login(LoginRequest request) {
        return signIn(request, UserRole.USER);
    }

    @Transactional(noRollbackFor = ApplicationException.class)
    public SessionTokens adminLogin(LoginRequest request) {
        return signIn(request, UserRole.ADMIN);
    }

    private SessionTokens signIn(LoginRequest request, UserRole portal) {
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
        requireRole(user, portal);
        audit.record(
                portal == UserRole.ADMIN ? AuditAction.ADMIN_LOGIN_SUCCEEDED : AuditAction.LOGIN_SUCCEEDED,
                user.getId());

        return sessions.start(user);
    }

    @Transactional
    public void forgotPassword(String email) {
        users.findByEmail(normalize(email))
                .filter(User::isActive)
                .ifPresent(user -> requestEmail(user, TokenPurpose.PASSWORD_RESET));
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String passwordHash = passwords.encode(request.newPassword());
        User user = verificationTokens.consume(request.token(), TokenPurpose.PASSWORD_RESET);

        user.changePassword(passwordHash);
        onboarding.confirmEmail(user);
        sessions.revokeAll(user.getId());
        audit.record(AuditAction.PASSWORD_RESET, user.getId());
    }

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

    private void requireRole(User user, UserRole portal) {
        if (user.getRole() == portal) {
            return;
        }
        throw new ApplicationException(
                ErrorCode.FORBIDDEN,
                portal == UserRole.ADMIN
                        ? "This account is not an administrator"
                        : "Administrators sign in on the admin page");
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
