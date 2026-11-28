package com.airesearch.service.impl;

import com.airesearch.config.AiProperties;
import com.airesearch.dto.ProviderKey;
import com.airesearch.service.ChatModelFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.ai.deepseek.DeepSeekChatOptions;
import org.springframework.ai.deepseek.api.DeepSeekApi;
import org.springframework.ai.deepseek.api.DeepSeekApi.ChatCompletionRequest.Thinking;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeepSeekChatModelFactory implements ChatModelFactory {

    private static final double TEMPERATURE = 0.1;

    private final AiProperties properties;

    @Override
    public String modelName() {
        return properties.deepseek().model();
    }

    @Override
    public ChatModel create(ProviderKey key) {
        var api = DeepSeekApi.builder()
                .baseUrl(properties.deepseek().baseUrl())
                .apiKey(key.apiKey())
                .build();
        var options = DeepSeekChatOptions.builder();
        options.model(modelName());
        options.maxTokens(properties.deepseek().maxOutputTokens());
        options.temperature(TEMPERATURE);
        options.thinking(Thinking.DISABLED);

        return DeepSeekChatModel.builder()
                .deepSeekApi(api)
                .options(options.build())
                .build();
    }
}
