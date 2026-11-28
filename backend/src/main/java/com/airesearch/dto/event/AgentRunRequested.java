package com.airesearch.dto.event;

import java.util.UUID;

public record AgentRunRequested(UUID runId) implements DomainEvent {

    public static final String TYPE = "agent.run-requested";

    @Override
    public String topic() {
        return Topics.AGENT_RUNS;
    }

    @Override
    public String key() {
        return runId.toString();
    }

    @Override
    public String type() {
        return TYPE;
    }
}
