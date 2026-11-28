package com.airesearch.service;

import com.airesearch.dto.event.DomainEvent;

public interface OutboxService {

    void append(DomainEvent event);
}
