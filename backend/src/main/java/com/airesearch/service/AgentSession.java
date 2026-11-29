package com.airesearch.service;

import com.airesearch.config.AiSettings.AgentProperties;
import com.airesearch.dto.BillingDtos.TokenUsage;
import com.airesearch.dto.DocumentDtos.Passage;
import com.airesearch.entity.AgentRun;
import com.airesearch.entity.ChatMessage.Citation;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

final class AgentSession {

    static final String CONTEXT_KEY = "agentSession";
    private static final String TOOL_LIMIT_REACHED = "The run reached its tool call limit";

    private final AgentRun run;
    private final AgentProperties limits;
    private final BooleanSupplier stillRunning;
    private final Instant deadline;
    private final Map<String, Citation> evidence = new LinkedHashMap<>();
    private int toolCalls;
    private boolean toolLimitExceeded;
    private long inputTokens;
    private long outputTokens;

    AgentSession(AgentRun run, AgentProperties limits, BooleanSupplier stillRunning) {
        this.run = run;
        this.limits = limits;
        this.stillRunning = stillRunning;
        this.deadline = Instant.now().plus(limits.timeout());
    }

    UUID runId() {
        return run.getId();
    }

    UUID userId() {
        return run.getUserId();
    }

    UUID workspaceId() {
        return run.getWorkspaceId();
    }

    List<UUID> documentIds() {
        return run.getDocumentIds();
    }

    void requireCanContinue() {
        if (toolLimitExceeded) {
            throw new AgentStopped(TOOL_LIMIT_REACHED);
        }
        if (!stillRunning.getAsBoolean()) {
            throw new AgentStopped("The run was cancelled");
        }
        if (Instant.now().isAfter(deadline)) {
            throw new AgentStopped("The run reached its time limit");
        }
        if (inputTokens >= limits.maxInputTokens() || outputTokens >= limits.maxOutputTokens()) {
            throw new AgentStopped("The run reached its token limit");
        }
    }

    synchronized int nextToolCall() {
        requireCanContinue();
        if (toolCalls >= limits.maxToolCalls()) {
            toolLimitExceeded = true;
            throw new AgentStopped(TOOL_LIMIT_REACHED);
        }
        return ++toolCalls;
    }

    synchronized void addUsage(TokenUsage usage) {
        inputTokens += usage.inputTokens();
        outputTokens += usage.outputTokens();
    }

    synchronized TokenUsage usage() {
        return new TokenUsage(inputTokens, outputTokens);
    }

    synchronized List<Citation> remember(List<Passage> passages) {
        List<Citation> numbered = new ArrayList<>(passages.size());

        for (Passage passage : passages) {
            String key = passage.documentId() + ":" + passage.page() + ":" + passage.text();
            numbered.add(evidence.computeIfAbsent(key, ignored -> new Citation(
                    evidence.size() + 1,
                    passage.documentId(),
                    passage.fileName(),
                    passage.page(),
                    passage.text(),
                    passage.score())));
        }
        return numbered;
    }

    synchronized List<Citation> evidence() {
        return List.copyOf(evidence.values());
    }

    static final class AgentStopped extends RuntimeException {

        AgentStopped(String message) {
            super(message);
        }
    }
}
