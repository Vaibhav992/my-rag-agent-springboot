package com.airesearch.fakes;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.deepseek.DeepSeekChatOptions;

public final class FakeAi implements ChatModel {

    private static final int DIMENSIONS = 1024;

    public final AtomicInteger answerCalls = new AtomicInteger();

    public static float[] embed(String text) {
        float[] vector = new float[DIMENSIONS];
        for (String word : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (word.length() > 2) {
                vector[Math.floorMod(word.hashCode(), DIMENSIONS)] += 1;
            }
        }
        double length = 0;
        for (float value : vector) {
            length += value * value;
        }
        if (length == 0) {
            vector[0] = 1;
            return vector;
        }
        for (int i = 0; i < vector.length; i++) {
            vector[i] /= (float) Math.sqrt(length);
        }
        return vector;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        List<Message> messages = prompt.getInstructions();
        String system = messages.getFirst().getText();
        String everything = String.join("\n", messages.stream().map(this::textOf).toList());

        if (system.contains("strict fact checker")) {
            String score = everything.contains("SHAKY") ? "0.4" : "0.95";
            return reply(new AssistantMessage(
                    "{\"supported\": %s, \"relevant\": 0.97, \"cited\": 0.96}".formatted(score)));
        }
        answerCalls.incrementAndGet();
        if (system.contains("You research")) {
            return research(messages, everything);
        }
        String question = messages.getLast().getText();
        if (question.contains("NOCITE")) {
            return reply(new AssistantMessage("It is definitely blue."));
        }
        if (question.contains("LOWCONF")) {
            return reply(new AssistantMessage("SHAKY claim about the reactor [1]."));
        }
        return reply(new AssistantMessage("The reactor is cooled by liquid sodium [1]."));
    }

    @Override
    public ChatOptions getOptions() {
        return DeepSeekChatOptions.builder().build();
    }

    private ChatResponse research(List<Message> messages, String everything) {
        boolean searched = messages.stream()
                .anyMatch(message -> message.getMessageType() == MessageType.TOOL);
        if (!searched || everything.contains("LOOPFOREVER")) {
            var call = new AssistantMessage.ToolCall(
                    "call-" + answerCalls.get(),
                    "function",
                    "search_passages",
                    "{\"query\": \"reactor coolant sodium\"}");
            return reply(AssistantMessage.builder().content("").toolCalls(List.of(call)).build());
        }
        return reply(new AssistantMessage("Report: the reactor coolant is liquid sodium [1]."));
    }

    private String textOf(Message message) {
        return message.getText() == null ? "" : message.getText();
    }

    private ChatResponse reply(AssistantMessage message) {
        var metadata = ChatResponseMetadata.builder().usage(new DefaultUsage(900, 100)).build();
        return new ChatResponse(List.of(new Generation(message)), metadata);
    }
}
