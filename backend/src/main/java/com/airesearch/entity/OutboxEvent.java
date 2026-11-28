package com.airesearch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "outbox_event")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String topic;

    @Column(name = "event_key")
    private String eventKey;

    private String type;

    private int version;

    @JdbcTypeCode(SqlTypes.JSON)
    private String payload;

    private Instant occurredAt;

    private Instant publishedAt;

    public static OutboxEvent create(String topic, String eventKey, String type, int version, String payload) {
        OutboxEvent event = new OutboxEvent();
        event.topic = topic;
        event.eventKey = eventKey;
        event.type = type;
        event.version = version;
        event.payload = payload;
        event.occurredAt = Instant.now();
        return event;
    }

    public void markPublished() {
        publishedAt = Instant.now();
    }
}
