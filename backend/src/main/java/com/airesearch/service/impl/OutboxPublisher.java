package com.airesearch.service.impl;

import com.airesearch.dto.event.EventEnvelope;
import com.airesearch.entity.OutboxEvent;
import com.airesearch.repository.OutboxEventRepository;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class OutboxPublisher {

    static final int BATCH_SIZE = 50;
    private static final long SEND_TIMEOUT_SECONDS = 15;

    private final OutboxEventRepository outboxEvents;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;

    @Transactional
    public int publishBatch() {
        List<OutboxEvent> batch = outboxEvents.lockUnpublished(BATCH_SIZE);
        batch.forEach(this::publish);
        return batch.size();
    }

    private void publish(OutboxEvent event) {
        var envelope = new EventEnvelope(
                event.getId(),
                event.getType(),
                event.getVersion(),
                event.getOccurredAt(),
                jsonMapper.readTree(event.getPayload()));
        try {
            kafkaTemplate
                    .send(event.getTopic(), event.getEventKey(), jsonMapper.writeValueAsString(envelope))
                    .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing " + event.getId(), exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Could not publish " + event.getId(), exception);
        }
        event.markPublished();
    }
}
