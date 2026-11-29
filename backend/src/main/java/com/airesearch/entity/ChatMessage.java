package com.airesearch.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "chat_message")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID chatId;

    @Enumerated(EnumType.STRING)
    private MessageRole role;

    @Enumerated(EnumType.STRING)
    private AnswerStatus status;

    private String content;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<Citation> citations;

    private BigDecimal confidence;

    private Instant createdAt;

    public static ChatMessage question(UUID chatId, AnswerStatus status, String content, Instant askedAt) {
        return create(chatId, MessageRole.USER, status, content, List.of(), askedAt);
    }

    public static ChatMessage answer(
            UUID chatId, AnswerStatus status, String content, List<Citation> citations, BigDecimal confidence) {
        ChatMessage message = create(chatId, MessageRole.ASSISTANT, status, content, citations, Instant.now());
        message.confidence = confidence;
        return message;
    }

    private static ChatMessage create(
            UUID chatId,
            MessageRole role,
            AnswerStatus status,
            String content,
            List<Citation> citations,
            Instant createdAt) {
        ChatMessage message = new ChatMessage();
        message.chatId = chatId;
        message.role = role;
        message.status = status;
        message.content = content;
        message.citations = List.copyOf(citations);
        message.createdAt = createdAt;
        return message;
    }

    public enum AnswerStatus {
        DELIVERED,
        REFUSED,
        WITHHELD,
        FAILED
    }

    public enum MessageRole {
        USER,
        ASSISTANT
    }

    public record Citation(int number, UUID documentId, String fileName, int page, String excerpt, double score) {}
}
