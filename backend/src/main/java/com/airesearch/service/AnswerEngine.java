package com.airesearch.service;

import com.airesearch.dto.GeneratedAnswer;
import com.airesearch.dto.ProviderKey;
import java.util.List;
import org.springframework.ai.chat.messages.Message;

public interface AnswerEngine {

    GeneratedAnswer generate(ProviderKey key, List<Message> messages);
}
