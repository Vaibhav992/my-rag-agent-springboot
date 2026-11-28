package com.airesearch.mapper;

import com.airesearch.config.MapStructConfig;
import com.airesearch.dto.WorkspaceResponse;
import com.airesearch.entity.WorkspaceMember;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapStructConfig.class)
public interface WorkspaceMapper {

    @Mapping(target = "id", source = "workspace.id")
    @Mapping(target = "name", source = "workspace.name")
    @Mapping(target = "createdAt", source = "workspace.createdAt")
    WorkspaceResponse toResponse(WorkspaceMember membership);
}
