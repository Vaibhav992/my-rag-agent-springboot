package com.airesearch.service;

import com.airesearch.dto.OAuthProfile;
import com.airesearch.dto.SessionTokens;

public interface OAuthLoginService {

    SessionTokens login(OAuthProfile profile);
}
