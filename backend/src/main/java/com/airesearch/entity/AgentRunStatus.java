package com.airesearch.entity;

public enum AgentRunStatus {
    QUEUED,
    RUNNING,
    COMPLETED,
    WITHHELD,
    FAILED,
    CANCELLED;

    public boolean isFinished() {
        return this != QUEUED && this != RUNNING;
    }
}
