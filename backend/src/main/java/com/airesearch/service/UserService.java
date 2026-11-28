package com.airesearch.service;

import com.airesearch.dto.PageResponse;
import com.airesearch.dto.UserResponse;
import com.airesearch.entity.UserStatus;
import java.util.UUID;

public interface UserService {

    UserResponse get(UUID userId);

    PageResponse<UserResponse> list(UUID adminId, int page, int size);

    UserResponse changeStatus(UUID adminId, UUID userId, UserStatus status);
}
