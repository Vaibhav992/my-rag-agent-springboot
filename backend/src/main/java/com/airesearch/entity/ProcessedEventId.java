package com.airesearch.entity;

import jakarta.persistence.Embeddable;
import java.util.UUID;

@Embeddable
public record ProcessedEventId(String consumer, UUID eventId) {}
