package com.airesearch.mapper;

import com.airesearch.config.MapStructConfig;
import com.airesearch.dto.ChatMessageResponse;
import com.airesearch.dto.ChatSummary;
import com.airesearch.entity.Chat;
import com.airesearch.entity.ChatMessage;
import org.mapstruct.Mapper;

@Mapper(config = MapStructConfig.class)
public interface ChatMapper {

    ChatSummary toSummary(Chat chat);

    ChatMessageResponse toResponse(ChatMessage message);
}
