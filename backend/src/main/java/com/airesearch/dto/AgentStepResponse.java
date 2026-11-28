package com.airesearch.dto;

import java.time.Instant;

public record AgentStepResponse(int number, String tool, String arguments, String outcome, Instant createdAt) {}
