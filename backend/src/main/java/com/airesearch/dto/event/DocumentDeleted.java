package com.airesearch.dto.event;

import java.util.UUID;

public record DocumentDeleted(UUID documentId, String storageKey, String uploadId) implements DomainEvent {

    public static final String TYPE = "document.deleted";

    @Override
    public String topic() {
        return Topics.DOCUMENT_CLEANUP;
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
