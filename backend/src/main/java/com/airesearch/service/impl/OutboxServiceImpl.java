package com.airesearch.service.impl;

import com.airesearch.dto.event.DomainEvent;
import com.airesearch.entity.OutboxEvent;
import com.airesearch.repository.OutboxEventRepository;
import com.airesearch.service.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class OutboxServiceImpl implements OutboxService {

    private final OutboxEventRepository outboxEvents;
    private final ApplicationEventPublisher applicationEvents;
    private final JsonMapper jsonMapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void append(DomainEvent event) {
        outboxEvents.save(OutboxEvent.create(
                event.topic(), event.key(), event.type(), event.version(), jsonMapper.writeValueAsString(event)));
        applicationEvents.publishEvent(new OutboxAppended());
    }
}
