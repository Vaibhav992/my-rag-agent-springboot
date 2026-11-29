package com.airesearch.service;

import com.airesearch.dto.BillingDtos.ProviderKey;
import com.airesearch.dto.BillingDtos.TokenUsage;
import com.airesearch.dto.ChatDtos.GeneratedAnswer;
import com.airesearch.exception.ApplicationException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tokenizer.JTokkitTokenCountEstimator;
import org.springframework.ai.tokenizer.TokenCountEstimator;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AnswerEngine {

    private final ChatModelFactory chatModels;
    private final TokenCountEstimator estimator = new JTokkitTokenCountEstimator();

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

        String text = text(response);
        TokenUsage usage = usage(response);
        if (usage.total() == 0) {
            long input = messages.stream()
                    .mapToLong(message -> estimator.estimate(message.getText()))
                    .sum();
            usage = new TokenUsage(input, estimator.estimate(text));
        }
        return new GeneratedAnswer(text, usage);
    }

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
