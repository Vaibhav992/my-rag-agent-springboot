package com.airesearch.dto.event;

import java.util.UUID;

public record IngestionRequested(UUID documentId, int fromPage) implements DomainEvent {

    public static final String TYPE = "document.ingestion-requested";

    @Override
    public String topic() {
        return Topics.DOCUMENT_INGESTION;
    }

    @Override
    public String key() {
        return documentId.toString();
    }

    @Override
    public String type() {
        return TYPE;
    }
}
