package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.airesearch.dto.event.Events.EmailRequested;
import com.airesearch.dto.event.Topics;
import com.airesearch.entity.VerificationToken.TokenPurpose;
import com.airesearch.service.OutboxService;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.kafka.KafkaContainer;

class EventBackboneIT extends IntegrationTest {

    @Autowired
    private OutboxService outbox;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private KafkaContainer kafka;

    @Test
    void discardsEventsOfARolledBackTransaction() {
        UUID userId = UUID.randomUUID();

        transactions.executeWithoutResult(status -> {
            outbox.append(new EmailRequested(userId, TokenPurpose.EMAIL_VERIFICATION));
            status.setRollbackOnly();
        });

        assertThat(countEvents(userId)).isZero();
    }

    @Test
    void handlesARedeliveredEventOnlyOnce() {
        String email = uniqueEmail();
        register(email);
        awaitToken(email, "Verify your email");
        var event = jdbcClient.sql("""
                SELECT json_build_object(
                           'eventId', e.id, 'type', e.type, 'version', e.version,
                           'occurredAt', e.occurred_at, 'payload', e.payload)::text
                FROM outbox_event e JOIN app_user u ON u.id::text = e.event_key
                WHERE u.email = CAST(:email AS citext) AND e.published_at IS NOT NULL
                """).param("email", email).query(String.class).single();

        kafkaTemplate.send(Topics.NOTIFICATIONS, "redelivery", event).join();
        String marker = uniqueEmail();
        register(marker);
        awaitToken(marker, "Verify your email");

        await().during(Duration.ofSeconds(2))
                .atMost(Duration.ofSeconds(5))
                .until(() -> mailsTo(email, "Verify your email").size() == 1);
    }

    @Test
    void movesUnreadableMessagesToTheDeadLetterTopic() {
        String poison = "not-json-" + UUID.randomUUID();

        kafkaTemplate.send(Topics.NOTIFICATIONS, "poison", poison).join();

        assertThat(readDeadLetters(poison)).contains(poison);
    }

    private long countEvents(UUID key) {
        return jdbcClient
                .sql("SELECT count(*) FROM outbox_event WHERE event_key = :key")
                .param("key", key.toString())
                .query(Long.class)
                .single();
    }

    private List<String> readDeadLetters(String expected) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG,
                "dead-letter-test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest");
        List<String> values = new ArrayList<>();
        try (var consumer = new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of(Topics.DEAD_LETTER));
            await().atMost(Duration.ofSeconds(30)).until(() -> {
                consumer.poll(Duration.ofMillis(500)).forEach(record -> values.add(record.value()));
                return values.contains(expected);
            });
        }
        return values;
    }
}
