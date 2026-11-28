package com.airesearch.mapper;

import com.airesearch.config.MapStructConfig;
import com.airesearch.dto.AuditLogResponse;
import com.airesearch.entity.AuditLog;
import org.mapstruct.Mapper;

@Mapper(config = MapStructConfig.class)
public interface AuditLogMapper {

    AuditLogResponse toResponse(AuditLog auditLog);
}
