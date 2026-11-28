package com.airesearch.service;

import com.airesearch.dto.AgentRunResponse;
import com.airesearch.dto.AgentStepResponse;
import com.airesearch.dto.StartAgentRunRequest;
import java.util.List;
import java.util.UUID;

public interface AgentRunService {

    AgentRunResponse start(UUID userId, UUID workspaceId, StartAgentRunRequest request);

    List<AgentRunResponse> list(UUID userId, UUID workspaceId);

    AgentRunResponse get(UUID userId, UUID workspaceId, UUID runId);

    List<AgentStepResponse> steps(UUID userId, UUID workspaceId, UUID runId);

    AgentRunResponse cancel(UUID userId, UUID workspaceId, UUID runId);

    void execute(UUID runId);

    void markFailed(UUID runId);
}
