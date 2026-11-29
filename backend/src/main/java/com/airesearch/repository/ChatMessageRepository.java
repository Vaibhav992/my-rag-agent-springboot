package com.airesearch.repository;

import com.airesearch.entity.ChatMessage;
import com.airesearch.entity.ChatMessage.AnswerStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {

    List<ChatMessage> findByChatIdOrderByCreatedAt(UUID chatId);

    List<ChatMessage> findTop20ByChatIdAndStatusOrderByCreatedAtDesc(UUID chatId, AnswerStatus status);
}
