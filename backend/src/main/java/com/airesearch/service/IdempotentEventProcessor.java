package com.airesearch.service;

import com.airesearch.repository.ProcessedEventRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class IdempotentEventProcessor {

    private final ProcessedEventRepository processedEvents;

    @Transactional
    public void processOnce(String consumer, UUID eventId, Runnable handler) {
        if (processedEvents.claim(consumer, eventId) == 1) {
            handler.run();
        }
    }
}
