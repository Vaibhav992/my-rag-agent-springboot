package com.airesearch.service;

import java.util.UUID;

public interface IdempotentEventProcessor {

    void processOnce(String consumer, UUID eventId, Runnable handler);
}
