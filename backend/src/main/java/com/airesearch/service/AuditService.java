package com.airesearch.service;

import com.airesearch.dto.AuditLogFilter;
import com.airesearch.dto.AuditLogResponse;
import com.airesearch.dto.PageResponse;
import com.airesearch.entity.AuditAction;
import java.util.Map;
import java.util.UUID;

public interface AuditService {

    void record(AuditAction action, UUID actorId);

    void record(
            AuditAction action, UUID actorId, String targetType, UUID targetId, Map<String, String> details);

    PageResponse<AuditLogResponse> search(UUID adminId, AuditLogFilter filter, int page, int size);
}
