package com.airesearch.mapper;

import com.airesearch.config.MapStructConfig;
import com.airesearch.dto.ApiKeyResponse;
import com.airesearch.entity.ApiKeySecret;
import org.mapstruct.Mapper;

@Mapper(config = MapStructConfig.class)
public interface ApiKeyMapper {

    ApiKeyResponse toResponse(ApiKeySecret apiKey);
}
