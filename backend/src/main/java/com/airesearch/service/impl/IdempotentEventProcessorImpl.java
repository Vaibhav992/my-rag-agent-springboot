package com.airesearch.service.impl;

import com.airesearch.repository.ProcessedEventRepository;
import com.airesearch.service.IdempotentEventProcessor;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class IdempotentEventProcessorImpl implements IdempotentEventProcessor {

    private final ProcessedEventRepository processedEvents;

    @Override
    @Transactional
    public void processOnce(String consumer, UUID eventId, Runnable handler) {
        if (processedEvents.claim(consumer, eventId) == 1) {
            handler.run();
        }
    }
}
