package com.airesearch.service;

import com.airesearch.entity.User;

public interface PasswordService {

    String encode(String rawPassword);

    boolean matches(String rawPassword, User user);
}
