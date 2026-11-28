package com.airesearch.service.impl;

import com.airesearch.dto.AuditLogFilter;
import com.airesearch.dto.AuditLogResponse;
import com.airesearch.dto.PageResponse;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.AuditLog;
import com.airesearch.mapper.AuditLogMapper;
import com.airesearch.repository.AuditLogRepository;
import com.airesearch.service.AuditService;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private static final String USER_TARGET = "user";

    private final AuditLogRepository auditLogs;
    private final AuditLogMapper auditLogMapper;

    @Override
    @Transactional
    public void record(AuditAction action, UUID actorId) {
        record(action, actorId, USER_TARGET, actorId, Map.of());
    }

    @Override
    @Transactional
    public void record(
            AuditAction action, UUID actorId, String targetType, UUID targetId, Map<String, String> details) {
        auditLogs.save(AuditLog.create(
                action, actorId, targetType, targetId == null ? null : targetId.toString(), clientAddress(), details));
    }

    @Override
    @Transactional
    public PageResponse<AuditLogResponse> search(UUID adminId, AuditLogFilter filter, int page, int size) {
        var result = auditLogs.findAll(
                matching(filter),
                PageRequest.of(page, size, Sort.by("occurredAt").descending()));
        record(AuditAction.AUDIT_LOG_VIEWED, adminId);
        return PageResponse.from(result.map(auditLogMapper::toResponse));
    }

    private Specification<AuditLog> matching(AuditLogFilter filter) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.actorId() != null) {
                predicates.add(builder.equal(root.get("actorId"), filter.actorId()));
            }
            if (filter.action() != null) {
                predicates.add(builder.equal(root.get("action"), filter.action()));
            }
            if (filter.from() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("occurredAt"), filter.from()));
            }
            if (filter.to() != null) {
                predicates.add(builder.lessThan(root.get("occurredAt"), filter.to()));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private String clientAddress() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest().getRemoteAddr()
                : null;
    }
}
