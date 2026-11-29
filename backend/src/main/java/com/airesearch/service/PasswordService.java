package com.airesearch.service;

import com.airesearch.entity.User;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class PasswordService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final PasswordEncoder encoder;
    private final String decoyHash;

    public PasswordService(PasswordEncoder encoder) {
        this.encoder = encoder;
        this.decoyHash = encoder.encode(UUID.randomUUID().toString());
    }

    public String encode(String rawPassword) {
        if (isTooLong(rawPassword)) {
            throw new ApplicationException(ErrorCode.VALIDATION_FAILED, "The password is too long");
        }

        return encoder.encode(rawPassword);
    }

    public boolean matches(String rawPassword, User user) {
        boolean hasPassword = user != null && user.getPasswordHash() != null;

        String hash = hasPassword ? user.getPasswordHash() : decoyHash;
        boolean matches = !isTooLong(rawPassword) && encoder.matches(rawPassword, hash);

        return hasPassword && matches;
    }

    private boolean isTooLong(String rawPassword) {
        return rawPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;
    }
}
