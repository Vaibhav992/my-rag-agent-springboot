package com.airesearch.service.impl;

import com.airesearch.dto.TokenUsage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;

final class ChatResponses {

    private ChatResponses() {}

    static String text(ChatResponse response) {
        if (response == null || response.getResult() == null) {
            return "";
        }
        String text = response.getResult().getOutput().getText();
        return text == null ? "" : text.strip();
    }

    static TokenUsage usage(ChatResponse response) {
        if (response == null || response.getMetadata() == null) {
            return TokenUsage.NONE;
        }
        Usage usage = response.getMetadata().getUsage();
        return new TokenUsage(count(usage.getPromptTokens()), count(usage.getCompletionTokens()));
    }

    private static long count(Integer tokens) {
        return tokens == null ? 0 : tokens;
    }
}
