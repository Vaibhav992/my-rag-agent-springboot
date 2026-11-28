package com.airesearch.service.impl;

import com.airesearch.config.SecurityProperties;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.User;
import com.airesearch.service.AuditService;
import com.airesearch.service.CreditService;
import com.airesearch.service.UserOnboardingService;
import com.airesearch.service.WorkspaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserOnboardingServiceImpl implements UserOnboardingService {

    private final WorkspaceService workspaces;
    private final AuditService audit;
    private final CreditService credits;
    private final SecurityProperties properties;

    @Override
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
        }
    }
}
