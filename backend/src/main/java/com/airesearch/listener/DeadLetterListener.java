package com.airesearch.listener;

import com.airesearch.dto.event.EventEnvelope;
import com.airesearch.dto.event.Events.AgentRunRequested;
import com.airesearch.dto.event.Events.IngestionRequested;
import com.airesearch.dto.event.Topics;
import com.airesearch.service.AgentRunService;
import com.airesearch.service.IngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeadLetterListener {

    private final IngestionService ingestion;
    private final AgentRunService agentRuns;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = Topics.DEAD_LETTER, groupId = "${spring.application.name}-dead-letter")
    void onDeadLetter(String message) {
        try {
            EventEnvelope envelope = jsonMapper.readValue(message, EventEnvelope.class);

            if (IngestionRequested.TYPE.equals(envelope.type())) {
                var request = jsonMapper.treeToValue(envelope.payload(), IngestionRequested.class);
                ingestion.markFailed(request.documentId());
            } else if (AgentRunRequested.TYPE.equals(envelope.type())) {
                var request = jsonMapper.treeToValue(envelope.payload(), AgentRunRequested.class);
                agentRuns.markFailed(request.runId());
            }
        } catch (JacksonException unreadable) {
            log.warn("An unreadable message is waiting on the dead letter topic");
        }
    }
}
