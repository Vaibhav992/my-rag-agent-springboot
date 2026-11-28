package com.airesearch.mapper;

import com.airesearch.config.MapStructConfig;
import com.airesearch.dto.AgentRunResponse;
import com.airesearch.dto.AgentStepResponse;
import com.airesearch.entity.AgentRun;
import com.airesearch.entity.AgentStep;
import org.mapstruct.Mapper;

@Mapper(config = MapStructConfig.class)
public interface AgentRunMapper {

    AgentRunResponse toResponse(AgentRun run);

    AgentStepResponse toResponse(AgentStep step);
}
