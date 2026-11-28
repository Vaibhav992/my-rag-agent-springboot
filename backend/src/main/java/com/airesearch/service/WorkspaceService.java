package com.airesearch.service;

import com.airesearch.dto.WorkspaceResponse;
import com.airesearch.entity.User;
import com.airesearch.entity.WorkspaceMember;
import java.util.List;
import java.util.UUID;

public interface WorkspaceService {

    void createDefaultWorkspace(User owner);

    WorkspaceResponse create(UUID userId, String name);

    List<WorkspaceResponse> list(UUID userId);

    WorkspaceResponse get(UUID userId, UUID workspaceId);

    WorkspaceResponse rename(UUID userId, UUID workspaceId, String name);

    void delete(UUID userId, UUID workspaceId);

    WorkspaceMember requireMember(UUID userId, UUID workspaceId);
}
