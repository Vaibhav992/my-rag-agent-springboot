package com.airesearch.service;

import com.airesearch.dto.AnswerResponse;
import com.airesearch.dto.ChatMessageResponse;
import com.airesearch.dto.ChatSummary;
import com.airesearch.dto.CreateChatRequest;
import java.util.List;
import java.util.UUID;

public interface ChatService {

    ChatSummary create(UUID userId, UUID workspaceId, CreateChatRequest request);

    List<ChatSummary> list(UUID userId, UUID workspaceId);

    List<ChatMessageResponse> messages(UUID userId, UUID workspaceId, UUID chatId);

    AnswerResponse ask(UUID userId, UUID workspaceId, UUID chatId, String question);

    void flag(UUID userId, UUID workspaceId, UUID chatId, UUID messageId);

    void delete(UUID userId, UUID workspaceId, UUID chatId);
}
