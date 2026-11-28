package com.airesearch.service.impl;

import com.airesearch.dto.WorkspaceResponse;
import com.airesearch.dto.event.WorkspaceDeleting;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.User;
import com.airesearch.entity.Workspace;
import com.airesearch.entity.WorkspaceMember;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.mapper.WorkspaceMapper;
import com.airesearch.repository.WorkspaceMemberRepository;
import com.airesearch.repository.WorkspaceRepository;
import com.airesearch.service.AuditService;
import com.airesearch.service.WorkspaceService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkspaceServiceImpl implements WorkspaceService {

    private static final String DEFAULT_NAME = "My workspace";
    private static final String TARGET = "workspace";

    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository members;
    private final WorkspaceMapper workspaceMapper;
    private final AuditService audit;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional
    public void createDefaultWorkspace(User owner) {
        create(owner.getId(), DEFAULT_NAME);
    }

    @Override
    @Transactional
    public WorkspaceResponse create(UUID userId, String name) {
        Workspace workspace = workspaces.save(Workspace.create(name.strip()));
        WorkspaceMember membership = members.save(WorkspaceMember.owner(workspace, userId));
        audit.record(AuditAction.WORKSPACE_CREATED, userId, TARGET, workspace.getId(), Map.of());
        return workspaceMapper.toResponse(membership);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkspaceResponse> list(UUID userId) {
        return members.findByUserIdOrderByCreatedAt(userId).stream()
                .map(workspaceMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WorkspaceResponse get(UUID userId, UUID workspaceId) {
        return workspaceMapper.toResponse(requireMember(userId, workspaceId));
    }

    @Override
    @Transactional
    public WorkspaceResponse rename(UUID userId, UUID workspaceId, String name) {
        WorkspaceMember membership = requireOwner(userId, workspaceId);
        membership.getWorkspace().rename(name.strip());
        audit.record(AuditAction.WORKSPACE_RENAMED, userId, TARGET, workspaceId, Map.of());
        return workspaceMapper.toResponse(membership);
    }

    @Override
    @Transactional
    public void delete(UUID userId, UUID workspaceId) {
        WorkspaceMember membership = requireOwner(userId, workspaceId);
        events.publishEvent(new WorkspaceDeleting(workspaceId));
        members.delete(membership);
        workspaces.delete(membership.getWorkspace());
        audit.record(AuditAction.WORKSPACE_DELETED, userId, TARGET, workspaceId, Map.of());
    }

    @Override
    @Transactional(readOnly = true)
    public WorkspaceMember requireMember(UUID userId, UUID workspaceId) {
        return members.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "Workspace not found"));
    }

    private WorkspaceMember requireOwner(UUID userId, UUID workspaceId) {
        WorkspaceMember membership = requireMember(userId, workspaceId);
        if (!membership.isOwner()) {
            throw new ApplicationException(ErrorCode.FORBIDDEN, "Only the workspace owner can do this");
        }
        return membership;
    }
}
