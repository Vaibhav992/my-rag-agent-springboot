package com.airesearch.repository;

import com.airesearch.entity.OutboxEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    @NativeQuery("""
            SELECT * FROM outbox_event
            WHERE published_at IS NULL
            ORDER BY occurred_at
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """)
    List<OutboxEvent> lockUnpublished(int limit);
}
