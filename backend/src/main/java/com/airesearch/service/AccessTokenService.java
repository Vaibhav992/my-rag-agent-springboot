package com.airesearch.service;

import com.airesearch.entity.User;

public interface AccessTokenService {

    String ISSUER = "ai-research-assistant";
    String ROLE_CLAIM = "role";

    String issue(User user);
}
