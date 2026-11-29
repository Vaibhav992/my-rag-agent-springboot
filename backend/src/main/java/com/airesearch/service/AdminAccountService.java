package com.airesearch.service;

import com.airesearch.config.SecuritySettings.SecurityProperties;
import com.airesearch.entity.User;
import com.airesearch.entity.User.UserRole;
import com.airesearch.repository.UserRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAccountService implements ApplicationRunner {

    private static final int MIN_PASSWORD_LENGTH = 10;

    private final UserRepository users;
    private final PasswordService passwords;
    private final UserOnboardingService onboarding;
    private final SessionService sessions;
    private final SecurityProperties properties;

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        synchronise();
    }

    @Transactional
    public void synchronise() {
        users.findByRole(UserRole.ADMIN).stream()
                .filter(user -> !properties.isAdminEmail(user.getEmail()))
                .forEach(this::withdraw);

        properties.adminEmails().stream()
                .map(email -> email.strip().toLowerCase(Locale.ROOT))
                .filter(StringUtils::hasText)
                .forEach(this::provide);
    }

    private void withdraw(User user) {
        user.demoteToUser();
        sessions.revokeAll(user.getId());
        log.info("Administrator access was withdrawn from user {}", user.getId());
    }

    private void provide(String email) {
        users.findByEmail(email).ifPresentOrElse(this::promoteIfVerified, () -> create(email));
    }

    private void promoteIfVerified(User user) {
        if (user.isEmailVerified()) {
            user.promoteToAdmin();
        }
    }

    private void create(String email) {
        String password = properties.adminPassword();
        if (!StringUtils.hasText(password)) {
            return;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException("ADMIN_PASSWORD needs at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        User user = users.save(User.register(email, passwords.encode(password), "Administrator"));
        onboarding.confirmEmail(user);
        log.info("Created the administrator account {}", user.getId());
    }
}
