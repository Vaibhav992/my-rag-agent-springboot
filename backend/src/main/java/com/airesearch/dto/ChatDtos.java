package com.airesearch.dto;

import com.airesearch.dto.BillingDtos.TokenUsage;
import com.airesearch.entity.Chat;
import com.airesearch.entity.ChatMessage;
import com.airesearch.entity.ChatMessage.AnswerStatus;
import com.airesearch.entity.ChatMessage.Citation;
import com.airesearch.entity.ChatMessage.MessageRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class ChatDtos {

    private ChatDtos() {}

    public record CreateChatRequest(
            @NotBlank @Size(max = 150) String title,

            @Size(max = 50) List<@NotNull UUID> documentIds) {}

    public record ChatSummary(UUID id, String title, Set<UUID> documentIds, Instant createdAt) {

        public static ChatSummary from(Chat chat) {
            return new ChatSummary(
                    chat.getId(),
                    chat.getTitle(),
                    chat.getDocumentIds(),
                    chat.getCreatedAt());
        }
    }

    public record ChatMessageResponse(
            UUID id,
            MessageRole role,
            AnswerStatus status,
            String content,
            List<Citation> citations,
            BigDecimal confidence,
            Instant createdAt) {

        public static ChatMessageResponse from(ChatMessage message) {
            return new ChatMessageResponse(
                    message.getId(),
                    message.getRole(),
                    message.getStatus(),
                    message.getContent(),
                    message.getCitations(),
                    message.getConfidence(),
                    message.getCreatedAt());
        }
    }

    public record AskRequest(@NotBlank @Size(max = 2000) String question) {}

    public record AnswerResponse(
            UUID messageId,
            AnswerStatus status,
            String answer,
            List<Citation> citations,
            BigDecimal confidence,
            long creditsCharged) {}

    public record AnswerProgress(UUID chatId, String stage) {}

    public record GeneratedAnswer(String text, TokenUsage usage) {}

    public record Verdict(double supported, double relevant, double cited, TokenUsage usage, String verifier) {

        public double confidence() {
            return Math.min(supported, Math.min(relevant, cited));
        }
    }

    public record Assessment(
            AnswerStatus status,
            String reason,
            List<Citation> citations,
            BigDecimal confidence,
            String verifier,
            TokenUsage verifierUsage) {

        public boolean isDelivered() {
            return status == AnswerStatus.DELIVERED;
        }
    }
}
