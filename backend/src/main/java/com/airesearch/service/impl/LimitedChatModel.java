package com.airesearch.service.impl;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

final class LimitedChatModel implements ChatModel {

    private final ChatModel delegate;
    private final AgentSession session;

    LimitedChatModel(ChatModel delegate, AgentSession session) {
        this.delegate = delegate;
        this.session = session;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        session.requireCanContinue();
        ChatResponse response = delegate.call(prompt);
        session.addUsage(ChatResponses.usage(response));
        return response;
    }

    @Override
    public ChatOptions getOptions() {
        return delegate.getOptions();
    }

    @Override
    @SuppressWarnings("deprecation")
    public ChatOptions getDefaultOptions() {
        return delegate.getDefaultOptions();
    }
}
