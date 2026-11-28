package com.airesearch.service.impl;

import com.airesearch.entity.TokenPurpose;
import com.airesearch.entity.User;
import com.airesearch.entity.VerificationToken;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.repository.VerificationTokenRepository;
import com.airesearch.service.VerificationTokenService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VerificationTokenServiceImpl implements VerificationTokenService {

    private final VerificationTokenRepository tokens;

    @Override
    @Transactional
    public String issue(User user, TokenPurpose purpose) {
        tokens.consumeOutstanding(user.getId(), purpose, Instant.now());
        String rawToken = SecureTokens.generate();
        tokens.save(VerificationToken.issue(user, purpose, SecureTokens.hash(rawToken)));
        return rawToken;
    }

    @Override
    @Transactional
    public User consume(String rawToken, TokenPurpose purpose) {
        VerificationToken token = tokens.findByTokenHash(SecureTokens.hash(rawToken))
                .filter(candidate -> candidate.isUsableFor(purpose))
                .orElseThrow(
                        () -> new ApplicationException(ErrorCode.INVALID_TOKEN, "The link is invalid or has expired"));
        token.consume();
        return token.getUser();
    }
}
