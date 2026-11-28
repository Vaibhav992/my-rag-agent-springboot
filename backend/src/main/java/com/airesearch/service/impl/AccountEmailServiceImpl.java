package com.airesearch.service.impl;

import com.airesearch.config.AppProperties;
import com.airesearch.dto.event.EmailRequested;
import com.airesearch.entity.TokenPurpose;
import com.airesearch.entity.User;
import com.airesearch.repository.UserRepository;
import com.airesearch.service.AccountEmailService;
import com.airesearch.service.EmailSender;
import com.airesearch.service.VerificationTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountEmailServiceImpl implements AccountEmailService {

    private static final String BODY = """
            %s by opening this link:

            %s/%s?token=%s

            If you did not ask for this, you can ignore this email.
            """;

    private final UserRepository users;
    private final VerificationTokenService verificationTokens;
    private final EmailSender emailSender;
    private final AppProperties properties;

    @Override
    @Transactional
    public void send(EmailRequested request) {
        users.findById(request.userId()).filter(User::isActive).ifPresent(user -> sendLink(user, request.purpose()));
    }

    private void sendLink(User user, TokenPurpose purpose) {
        EmailContent content = contentFor(purpose);
        String token = verificationTokens.issue(user, purpose);
        String body = BODY.formatted(content.action(), properties.frontendUrl(), content.path(), token);

        emailSender.send(user.getEmail(), content.subject(), body);
    }

    private EmailContent contentFor(TokenPurpose purpose) {
        return switch (purpose) {
            case EMAIL_VERIFICATION ->
                new EmailContent("Verify your email", "Confirm your email address", "verify-email");
            case PASSWORD_RESET -> new EmailContent("Reset your password", "Choose a new password", "reset-password");
        };
    }

    private record EmailContent(String subject, String action, String path) {}
}
