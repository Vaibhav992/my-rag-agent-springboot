package com.airesearch.dto;

import com.airesearch.entity.AgentRun;
import com.airesearch.entity.AgentRun.AgentRunStatus;
import com.airesearch.entity.AgentStep;
import com.airesearch.entity.ChatMessage.Citation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AgentDtos {

    private AgentDtos() {}

    public record StartAgentRunRequest(
            @NotBlank @Size(max = 2000) String goal,

            @Size(max = 50) List<@NotNull UUID> documentIds) {}

    public record AgentRunResponse(
            UUID id,
            String goal,
            AgentRunStatus status,
            String result,
            List<Citation> citations,
            String failureReason,
            BigDecimal confidence,
            long credits,
            Instant createdAt,
            Instant finishedAt) {

        public static AgentRunResponse from(AgentRun run) {
            return new AgentRunResponse(
                    run.getId(),
                    run.getGoal(),
                    run.getStatus(),
                    run.getResult(),
                    run.getCitations(),
                    run.getFailureReason(),
                    run.getConfidence(),
                    run.getCredits(),
                    run.getCreatedAt(),
                    run.getFinishedAt());
        }
    }

    public record AgentStepResponse(int number, String tool, String arguments, String outcome, Instant createdAt) {

        public static AgentStepResponse from(AgentStep step) {
            return new AgentStepResponse(
                    step.getNumber(),
                    step.getTool(),
                    step.getArguments(),
                    step.getOutcome(),
                    step.getCreatedAt());
        }
    }
}
