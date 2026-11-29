package com.airesearch.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workspace_member")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkspaceMember {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id")
    private Workspace workspace;

    private UUID userId;

    @Enumerated(EnumType.STRING)
    private WorkspaceRole role;

    private Instant createdAt;

    public static WorkspaceMember owner(Workspace workspace, UUID userId) {
        WorkspaceMember member = new WorkspaceMember();
        member.workspace = workspace;
        member.userId = userId;
        member.role = WorkspaceRole.OWNER;
        member.createdAt = Instant.now();
        return member;
    }

    public boolean isOwner() {
        return role == WorkspaceRole.OWNER;
    }

    public enum WorkspaceRole {
        OWNER,
        MEMBER
    }
}
