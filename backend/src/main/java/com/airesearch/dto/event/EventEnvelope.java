package com.airesearch.dto.event;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record EventEnvelope(UUID eventId, String type, int version, Instant occurredAt, JsonNode payload) {}
