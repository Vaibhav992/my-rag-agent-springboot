package com.airesearch.service;

import com.airesearch.entity.TokenPurpose;
import com.airesearch.entity.User;

public interface VerificationTokenService {

    String issue(User user, TokenPurpose purpose);

    User consume(String rawToken, TokenPurpose purpose);
}
