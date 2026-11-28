package com.airesearch.service.impl;

import com.airesearch.dto.OAuthProfile;
import com.airesearch.dto.SessionTokens;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.User;
import com.airesearch.entity.UserIdentity;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.repository.UserIdentityRepository;
import com.airesearch.repository.UserRepository;
import com.airesearch.service.AuditService;
import com.airesearch.service.OAuthLoginService;
import com.airesearch.service.SessionService;
import com.airesearch.service.UserOnboardingService;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class OAuthLoginServiceImpl implements OAuthLoginService {

    private static final int MAX_DISPLAY_NAME_LENGTH = 100;

    private final UserRepository users;
    private final UserIdentityRepository identities;
    private final UserOnboardingService onboarding;
    private final SessionService sessions;
    private final AuditService audit;

    @Override
    @Transactional
    public SessionTokens login(OAuthProfile profile) {
        User user = identities
                .findByProviderAndProviderUserId(profile.provider(), profile.providerUserId())
                .map(UserIdentity::getUser)
                .orElseGet(() -> linkByVerifiedEmail(profile));

        if (!user.isActive()) {
            throw new ApplicationException(ErrorCode.ACCOUNT_DISABLED, "This account is disabled");
        }
        if (user.isEmailVerified()) {
            onboarding.confirmEmail(user);
        }

        var details = Map.of("provider", profile.provider().name());
        audit.record(AuditAction.OAUTH_LOGIN, user.getId(), "user", user.getId(), details);

        return sessions.start(user);
    }

    private User linkByVerifiedEmail(OAuthProfile profile) {
        if (!profile.emailVerified() || !StringUtils.hasText(profile.email())) {
            throw new ApplicationException(
                    ErrorCode.EMAIL_NOT_VERIFIED, "The provider did not return a verified email address");
        }

        String email = profile.email().strip().toLowerCase(Locale.ROOT);
        User user = users.findByEmail(email).orElseGet(() -> createUser(profile, email));

        if (!user.isEmailVerified()) {
            user.removePassword();
        }
        onboarding.confirmEmail(user);
        identities.save(UserIdentity.link(user, profile.provider(), profile.providerUserId()));

        return user;
    }

    private User createUser(OAuthProfile profile, String email) {
        String name = StringUtils.hasText(profile.displayName())
                ? profile.displayName().strip()
                : email;
        String displayName = name.substring(0, Math.min(name.length(), MAX_DISPLAY_NAME_LENGTH));

        return users.save(User.register(email, null, displayName));
    }
}
