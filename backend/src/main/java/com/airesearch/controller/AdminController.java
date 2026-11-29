package com.airesearch.controller;

import com.airesearch.dto.AdminDtos.AuditLogFilter;
import com.airesearch.dto.AdminDtos.AuditLogResponse;
import com.airesearch.dto.AdminDtos.ChangeStatusRequest;
import com.airesearch.dto.AdminDtos.RewrapResponse;
import com.airesearch.dto.AdminStats;
import com.airesearch.dto.AuthDtos.UserResponse;
import com.airesearch.dto.BillingDtos.CreditBalanceResponse;
import com.airesearch.dto.BillingDtos.GrantCreditsRequest;
import com.airesearch.dto.PageResponse;
import com.airesearch.entity.AuditAction;
import com.airesearch.security.CurrentUserId;
import com.airesearch.service.AdminStatsService;
import com.airesearch.service.ApiKeyService;
import com.airesearch.service.AuditService;
import com.airesearch.service.CreditService;
import com.airesearch.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Administration")
@RequiredArgsConstructor
public class AdminController {

    private final AdminStatsService adminStatsService;
    private final UserService userService;
    private final AuditService auditService;
    private final ApiKeyService apiKeyService;
    private final CreditService creditService;

    @GetMapping("/stats")
    AdminStats stats(
            @CurrentUserId UUID adminId, @RequestParam(defaultValue = "30") @Min(1) @Max(365) int days) {
        return adminStatsService.collect(adminId, days);
    }

    @PostMapping("/users/{userId}/credits")
    CreditBalanceResponse grantCredits(
            @CurrentUserId UUID adminId,
            @PathVariable UUID userId,
            @Valid @RequestBody GrantCreditsRequest request) {
        return creditService.grant(adminId, userId, request);
    }

    @PostMapping("/api-keys/rewrap")
    RewrapResponse rewrapApiKeys(@CurrentUserId UUID adminId) {
        return apiKeyService.rewrapAll(adminId);
    }

    @GetMapping("/users")
    PageResponse<UserResponse> users(
            @CurrentUserId UUID adminId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return userService.list(adminId, page, size);
    }

    @PatchMapping("/users/{userId}/status")
    UserResponse changeStatus(
            @CurrentUserId UUID adminId, @PathVariable UUID userId, @Valid @RequestBody ChangeStatusRequest request) {
        return userService.changeStatus(adminId, userId, request.status());
    }

    @GetMapping("/audit-logs")
    PageResponse<AuditLogResponse> auditLogs(
            @CurrentUserId UUID adminId,
            @RequestParam(required = false) UUID actorId,
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return auditService.search(adminId, new AuditLogFilter(actorId, action, from, to), page, size);
    }
}
