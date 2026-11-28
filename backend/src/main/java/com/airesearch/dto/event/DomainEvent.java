package com.airesearch.dto.event;

public interface DomainEvent {

    String topic();

    String key();

    String type();

    default int version() {
        return 1;
    }
}
