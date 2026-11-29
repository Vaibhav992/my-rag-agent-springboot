package com.airesearch.service;

import com.airesearch.entity.User;
import com.airesearch.entity.VerificationToken;
import com.airesearch.entity.VerificationToken.TokenPurpose;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.repository.VerificationTokenRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VerificationTokenService {

    private final VerificationTokenRepository tokens;

    @Transactional
    public String issue(User user, TokenPurpose purpose) {
        tokens.consumeOutstanding(user.getId(), purpose, Instant.now());
        String rawToken = SecureTokens.generate();
        tokens.save(VerificationToken.issue(user, purpose, SecureTokens.hash(rawToken)));
        return rawToken;
    }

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
