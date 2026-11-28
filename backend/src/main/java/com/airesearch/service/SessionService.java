package com.airesearch.service;

import com.airesearch.dto.SessionTokens;
import com.airesearch.entity.User;
import java.util.UUID;

public interface SessionService {

    SessionTokens start(User user);

    SessionTokens rotate(String rawToken);

    void end(String rawToken);

    void signOutEverywhere(UUID userId);

    void revokeAll(UUID userId);
}
