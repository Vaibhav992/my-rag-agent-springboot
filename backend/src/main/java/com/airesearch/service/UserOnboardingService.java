package com.airesearch.service;

import com.airesearch.entity.User;

public interface UserOnboardingService {

    void confirmEmail(User user);
}
