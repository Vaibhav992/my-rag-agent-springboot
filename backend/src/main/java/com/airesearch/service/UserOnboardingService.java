package com.airesearch.service;

import com.airesearch.config.SecuritySettings.SecurityProperties;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserOnboardingService {

    private final WorkspaceService workspaces;
    private final AuditService audit;
    private final CreditService credits;
    private final SecurityProperties properties;

    @Transactional
    public void confirmEmail(User user) {
        if (!user.isEmailVerified()) {
            user.markEmailVerified();
            workspaces.createDefaultWorkspace(user);
            audit.record(AuditAction.EMAIL_VERIFIED, user.getId());
        }
        credits.grantSignupCredits(user.getId());
        if (properties.isAdminEmail(user.getEmail())) {
            user.promoteToAdmin();
        } else {
            user.demoteToUser();
        }
    }
}
