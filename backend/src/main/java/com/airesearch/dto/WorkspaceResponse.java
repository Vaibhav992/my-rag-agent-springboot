package com.airesearch.dto;

import com.airesearch.entity.WorkspaceRole;
import java.time.Instant;
import java.util.UUID;

public record WorkspaceResponse(UUID id, String name, WorkspaceRole role, Instant createdAt) {}
