package com.airesearch.repository;

import com.airesearch.entity.ProcessedEvent;
import com.airesearch.entity.ProcessedEvent.ProcessedEventId;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, ProcessedEventId> {

    @Modifying
    @NativeQuery("""
            INSERT INTO processed_event (consumer, event_id)
            VALUES (:consumer, :eventId)
            ON CONFLICT DO NOTHING
            """)
    int claim(String consumer, UUID eventId);
}
