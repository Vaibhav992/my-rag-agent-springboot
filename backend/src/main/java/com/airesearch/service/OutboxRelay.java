package com.airesearch.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxPublisher publisher;

    @Async
    @TransactionalEventListener(OutboxService.Appended.class)
    public void publishAfterCommit() {
        drain();
    }

    @Scheduled(fixedDelayString = "${app.outbox.sweep-interval}")
    public void sweep() {
        drain();
    }

    private void drain() {
        try {
            while (publisher.publishBatch() == OutboxPublisher.BATCH_SIZE) {
                log.debug("Outbox batch published, continuing");
            }
        } catch (RuntimeException exception) {
            log.warn("Outbox publishing failed, events stay queued for the next attempt", exception);
        }
    }
}
