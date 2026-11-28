package com.airesearch.service.impl;

import com.airesearch.dto.GeneratedAnswer;
import com.airesearch.dto.ProviderKey;
import com.airesearch.dto.TokenUsage;
import com.airesearch.exception.ApplicationException;
import com.airesearch.service.AnswerEngine;
import com.airesearch.service.ChatModelFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tokenizer.JTokkitTokenCountEstimator;
import org.springframework.ai.tokenizer.TokenCountEstimator;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SpringAiAnswerEngine implements AnswerEngine {

    private final ChatModelFactory chatModels;
    private final TokenCountEstimator estimator = new JTokkitTokenCountEstimator();

    @Override
    public GeneratedAnswer generate(ProviderKey key, List<Message> messages) {
        ChatResponse response;
        try {
            response = ChatClient.create(chatModels.create(key))
                    .prompt()
                    .messages(messages)
                    .call()
                    .chatResponse();
        } catch (ApplicationException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw ProviderErrors.translate("DeepSeek", ProviderErrors.statusOf(exception), exception);
        }

        String text = ChatResponses.text(response);
        TokenUsage usage = ChatResponses.usage(response);
        if (usage.total() == 0) {
            long input = messages.stream()
                    .mapToLong(message -> estimator.estimate(message.getText()))
                    .sum();
            usage = new TokenUsage(input, estimator.estimate(text));
        }
        return new GeneratedAnswer(text, usage);
    }
}
