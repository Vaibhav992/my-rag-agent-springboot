package com.airesearch.service;

import com.airesearch.dto.event.DomainEvent;
import com.airesearch.entity.OutboxEvent;
import com.airesearch.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class OutboxService {

    private final OutboxEventRepository outboxEvents;
    private final ApplicationEventPublisher applicationEvents;
    private final JsonMapper jsonMapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public void append(DomainEvent event) {
        outboxEvents.save(OutboxEvent.create(
                event.topic(), event.key(), event.type(), event.version(), jsonMapper.writeValueAsString(event)));
        applicationEvents.publishEvent(new Appended());
    }

    public record Appended() {}
}
