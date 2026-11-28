package com.airesearch.service;

import com.airesearch.dto.PageResponse;
import com.airesearch.dto.UserResponse;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.User;
import com.airesearch.entity.UserStatus;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.mapper.UserMapper;
import com.airesearch.repository.UserRepository;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository users;
    private final SessionService sessions;
    private final AuditService audit;
    private final UserMapper userMapper;

    @Transactional(readOnly = true)
    public UserResponse get(UUID userId) {
        return userMapper.toResponse(find(userId));
    }

    @Transactional
    public PageResponse<UserResponse> list(UUID adminId, int page, int size) {
        var result = users.findAll(PageRequest.of(page, size, Sort.by("createdAt").descending()));
        audit.record(AuditAction.USERS_VIEWED, adminId);
        return PageResponse.from(result.map(userMapper::toResponse));
    }

    @Transactional
    public UserResponse changeStatus(UUID adminId, UUID userId, UserStatus status) {
        if (adminId.equals(userId)) {
            throw new ApplicationException(
                    ErrorCode.BUSINESS_RULE_VIOLATED, "Administrators cannot change their own status");
        }
        User user = find(userId);
        user.changeStatus(status);
        if (status == UserStatus.DISABLED) {
            sessions.revokeAll(userId);
        }
        audit.record(AuditAction.USER_STATUS_CHANGED, adminId, "user", userId, Map.of("status", status.name()));
        return userMapper.toResponse(user);
    }

    private User find(UUID userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "User not found"));
    }
}
