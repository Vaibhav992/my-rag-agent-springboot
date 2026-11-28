package com.airesearch.service.impl;

import com.airesearch.config.SecurityProperties;
import com.airesearch.dto.SessionTokens;
import com.airesearch.dto.TokenResponse;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.RefreshToken;
import com.airesearch.entity.User;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.mapper.UserMapper;
import com.airesearch.repository.RefreshTokenRepository;
import com.airesearch.service.AccessTokenService;
import com.airesearch.service.AuditService;
import com.airesearch.service.SessionService;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SessionServiceImpl implements SessionService {

    private final RefreshTokenRepository refreshTokens;
    private final AccessTokenService accessTokens;
    private final AuditService audit;
    private final UserMapper userMapper;
    private final SecurityProperties properties;

    @Override
    @Transactional
    public SessionTokens start(User user) {
        return issueTokens(user, UUID.randomUUID());
    }

    @Override
    @Transactional(noRollbackFor = ApplicationException.class)
    public SessionTokens rotate(String rawToken) {
        RefreshToken current = refreshTokens.findByTokenHash(SecureTokens.hash(rawToken))
                .orElseThrow(this::invalidSession);
        User user = current.getUser();

        if (current.isRevoked()) {
            refreshTokens.revokeFamily(current.getFamilyId(), Instant.now());
            audit.record(AuditAction.REFRESH_REUSE_DETECTED, user.getId());
            throw invalidSession();
        }
        if (current.isExpired() || !user.isActive()) {
            throw invalidSession();
        }

        current.revoke();
        return issueTokens(user, current.getFamilyId());
    }

    @Override
    @Transactional
    public void end(String rawToken) {
        refreshTokens.findByTokenHash(SecureTokens.hash(rawToken)).ifPresent(token -> {
            token.revoke();
            audit.record(AuditAction.LOGOUT, token.getUser().getId());
        });
    }

    @Override
    @Transactional
    public void signOutEverywhere(UUID userId) {
        revokeAll(userId);
        audit.record(AuditAction.LOGOUT_ALL, userId);
    }

    @Override
    @Transactional
    public void revokeAll(UUID userId) {
        refreshTokens.revokeAllForUser(userId, Instant.now());
    }

    private SessionTokens issueTokens(User user, UUID familyId) {
        String refreshToken = SecureTokens.generate();
        Instant expiresAt = Instant.now().plus(properties.refreshTokenTtl());
        refreshTokens.save(RefreshToken.issue(user, familyId, SecureTokens.hash(refreshToken), expiresAt));

        var response = new TokenResponse(
                accessTokens.issue(user), properties.accessTokenTtl().toSeconds(), userMapper.toResponse(user));

        return new SessionTokens(response, refreshToken);
    }

    private ApplicationException invalidSession() {
        return new ApplicationException(ErrorCode.UNAUTHORIZED, "The session is no longer valid, sign in again");
    }
}
