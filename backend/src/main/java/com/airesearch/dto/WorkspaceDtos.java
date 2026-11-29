package com.airesearch.dto;

import com.airesearch.entity.WorkspaceMember;
import com.airesearch.entity.WorkspaceMember.WorkspaceRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class WorkspaceDtos {

    private WorkspaceDtos() {}

    public record WorkspaceRequest(
            @NotBlank @Size(max = 100) String name) {}

    public record WorkspaceResponse(UUID id, String name, WorkspaceRole role, Instant createdAt) {

        public static WorkspaceResponse from(WorkspaceMember membership) {
            return new WorkspaceResponse(
                    membership.getWorkspace().getId(),
                    membership.getWorkspace().getName(),
                    membership.getRole(),
                    membership.getWorkspace().getCreatedAt());
        }
    }
}
