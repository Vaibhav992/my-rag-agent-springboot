package com.airesearch.service;

import com.airesearch.entity.ChatMessage.Citation;
import java.util.List;
import java.util.stream.Collectors;

final class PromptText {

    private PromptText() {}

    static String data(String text) {
        return text.replace("<", "&lt;");
    }

    static String sources(List<Citation> sources) {
        return sources.stream()
                .map(PromptText::source)
                .collect(Collectors.joining("\n", "<sources>\n", "\n</sources>"));
    }

    static String source(Citation source) {
        return "<source number=\"%d\" file=\"%s\" page=\"%d\">\n%s\n</source>".formatted(
                source.number(),
                data(source.fileName()).replace("\"", "'"),
                source.page(),
                data(source.excerpt()));
    }
}
