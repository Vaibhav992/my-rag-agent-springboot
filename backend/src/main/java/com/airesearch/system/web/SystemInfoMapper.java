package com.airesearch.system.web;

import com.airesearch.common.mapping.CentralMapperConfig;
import com.airesearch.system.application.SystemInfo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class)
public interface SystemInfoMapper {

    @Mapping(target = "name", source = "applicationName")
    SystemInfoResponse toResponse(SystemInfo systemInfo);
}
