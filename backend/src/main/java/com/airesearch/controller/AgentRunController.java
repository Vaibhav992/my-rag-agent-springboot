package com.airesearch.controller;

import com.airesearch.dto.AgentDtos.AgentRunResponse;
import com.airesearch.dto.AgentDtos.AgentStepResponse;
import com.airesearch.dto.AgentDtos.StartAgentRunRequest;
import com.airesearch.security.CurrentUserId;
import com.airesearch.service.AgentRunService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspaces/{workspaceId}/agent-runs")
@Tag(name = "Agents")
@RequiredArgsConstructor
public class AgentRunController {

    private final AgentRunService agentRunService;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    AgentRunResponse start(
            @CurrentUserId UUID userId,
            @PathVariable UUID workspaceId,
            @Valid @RequestBody StartAgentRunRequest request) {
        return agentRunService.start(userId, workspaceId, request);
    }

    @GetMapping
    List<AgentRunResponse> list(@CurrentUserId UUID userId, @PathVariable UUID workspaceId) {
        return agentRunService.list(userId, workspaceId);
    }

    @GetMapping("/{runId}")
    AgentRunResponse get(
            @CurrentUserId UUID userId, @PathVariable UUID workspaceId, @PathVariable UUID runId) {
        return agentRunService.get(userId, workspaceId, runId);
    }

    @GetMapping("/{runId}/steps")
    List<AgentStepResponse> steps(
            @CurrentUserId UUID userId, @PathVariable UUID workspaceId, @PathVariable UUID runId) {
        return agentRunService.steps(userId, workspaceId, runId);
    }

    @PostMapping("/{runId}/cancel")
    AgentRunResponse cancel(
            @CurrentUserId UUID userId, @PathVariable UUID workspaceId, @PathVariable UUID runId) {
        return agentRunService.cancel(userId, workspaceId, runId);
    }
}
