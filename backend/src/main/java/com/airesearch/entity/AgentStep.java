package com.airesearch.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "agent_step")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AgentStep {

    private static final int MAX_TEXT = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID runId;

    private int number;

    private String tool;

    private String arguments;

    private String outcome;

    private Instant createdAt;

    public static AgentStep record(UUID runId, int number, String tool, String arguments, String outcome) {
        AgentStep step = new AgentStep();
        step.runId = runId;
        step.number = number;
        step.tool = tool;
        step.arguments = abbreviate(arguments);
        step.outcome = abbreviate(outcome);
        step.createdAt = Instant.now();
        return step;
    }

    private static String abbreviate(String text) {
        return text.substring(0, Math.min(text.length(), MAX_TEXT));
    }
}
