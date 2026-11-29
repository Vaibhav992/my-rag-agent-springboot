package com.airesearch.listener;

import com.airesearch.dto.event.EventEnvelope;
import com.airesearch.dto.event.Events.DocumentDeleted;
import com.airesearch.dto.event.Events.IngestionRequested;
import com.airesearch.dto.event.Topics;
import com.airesearch.service.IngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class DocumentListener {

    private final IngestionService ingestion;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = Topics.DOCUMENT_INGESTION)
    void onIngestionRequested(String message) {
        EventEnvelope envelope = jsonMapper.readValue(message, EventEnvelope.class);
        IngestionRequested request = jsonMapper.treeToValue(envelope.payload(), IngestionRequested.class);

        ingestion.processWindow(request.documentId(), request.fromPage());
    }

    @KafkaListener(topics = Topics.DOCUMENT_CLEANUP)
    void onDocumentDeleted(String message) {
        EventEnvelope envelope = jsonMapper.readValue(message, EventEnvelope.class);
        DocumentDeleted event = jsonMapper.treeToValue(envelope.payload(), DocumentDeleted.class);

        ingestion.cleanUp(event.documentId(), event.storageKey(), event.uploadId());
    }
}
