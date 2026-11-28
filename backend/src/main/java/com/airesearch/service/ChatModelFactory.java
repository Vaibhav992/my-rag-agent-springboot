package com.airesearch.service;

import com.airesearch.dto.ProviderKey;
import org.springframework.ai.chat.model.ChatModel;

public interface ChatModelFactory {

    String modelName();

    ChatModel create(ProviderKey key);
}
