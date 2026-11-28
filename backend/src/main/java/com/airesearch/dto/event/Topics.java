package com.airesearch.dto.event;

public final class Topics {

    public static final String NOTIFICATIONS = "notifications";
    public static final String DOCUMENT_INGESTION = "doc.ingest";
    public static final String DOCUMENT_CLEANUP = "doc.delete";
    public static final String AGENT_RUNS = "agent.run";
    public static final String DEAD_LETTER = "dead-letter";

    private Topics() {}
}
