package com.airesearch.mapper;

import com.airesearch.config.MapStructConfig;
import com.airesearch.dto.DocumentResponse;
import com.airesearch.entity.Document;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapStructConfig.class)
public interface DocumentMapper {

    @Mapping(target = "progressPercent", expression = "java(document.progressPercent())")
    DocumentResponse toResponse(Document document);
}
