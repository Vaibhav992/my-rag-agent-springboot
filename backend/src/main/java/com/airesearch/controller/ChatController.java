package com.airesearch.controller;

import com.airesearch.dto.ChatDtos.AnswerResponse;
import com.airesearch.dto.ChatDtos.AskRequest;
import com.airesearch.dto.ChatDtos.ChatMessageResponse;
import com.airesearch.dto.ChatDtos.ChatSummary;
import com.airesearch.dto.ChatDtos.CreateChatRequest;
import com.airesearch.security.CurrentUserId;
import com.airesearch.service.ChatService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspaces/{workspaceId}/chats")
@Tag(name = "Chats")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ChatSummary create(
            @CurrentUserId UUID userId,
            @PathVariable UUID workspaceId,
            @Valid @RequestBody CreateChatRequest request) {
        return chatService.create(userId, workspaceId, request);
    }

    @GetMapping
    List<ChatSummary> list(@CurrentUserId UUID userId, @PathVariable UUID workspaceId) {
        return chatService.list(userId, workspaceId);
    }

    @GetMapping("/{chatId}/messages")
    List<ChatMessageResponse> messages(
            @CurrentUserId UUID userId, @PathVariable UUID workspaceId, @PathVariable UUID chatId) {
        return chatService.messages(userId, workspaceId, chatId);
    }

    @PostMapping("/{chatId}/messages")
    AnswerResponse ask(
            @CurrentUserId UUID userId,
            @PathVariable UUID workspaceId,
            @PathVariable UUID chatId,
            @Valid @RequestBody AskRequest request) {
        return chatService.ask(userId, workspaceId, chatId, request.question());
    }

    @PostMapping("/{chatId}/messages/{messageId}/flag")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void flag(
            @CurrentUserId UUID userId,
            @PathVariable UUID workspaceId,
            @PathVariable UUID chatId,
            @PathVariable UUID messageId) {
        chatService.flag(userId, workspaceId, chatId, messageId);
    }

    @DeleteMapping("/{chatId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@CurrentUserId UUID userId, @PathVariable UUID workspaceId, @PathVariable UUID chatId) {
        chatService.delete(userId, workspaceId, chatId);
    }
}
