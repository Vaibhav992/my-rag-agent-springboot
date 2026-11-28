package com.airesearch.mapper;

import com.airesearch.config.MapStructConfig;
import com.airesearch.dto.AiInteractionResponse;
import com.airesearch.entity.AiInteraction;
import org.mapstruct.Mapper;

@Mapper(config = MapStructConfig.class)
public interface AiInteractionMapper {

    AiInteractionResponse toResponse(AiInteraction interaction);
}
