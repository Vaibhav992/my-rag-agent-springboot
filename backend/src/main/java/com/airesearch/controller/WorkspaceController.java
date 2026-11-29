package com.airesearch.controller;

import com.airesearch.dto.WorkspaceDtos.WorkspaceRequest;
import com.airesearch.dto.WorkspaceDtos.WorkspaceResponse;
import com.airesearch.security.CurrentUserId;
import com.airesearch.service.WorkspaceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspaces")
@Tag(name = "Workspaces")
@RequiredArgsConstructor
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    WorkspaceResponse create(@CurrentUserId UUID userId, @Valid @RequestBody WorkspaceRequest request) {
        return workspaceService.create(userId, request.name());
    }

    @GetMapping
    List<WorkspaceResponse> list(@CurrentUserId UUID userId) {
        return workspaceService.list(userId);
    }

    @GetMapping("/{workspaceId}")
    WorkspaceResponse get(@CurrentUserId UUID userId, @PathVariable UUID workspaceId) {
        return workspaceService.get(userId, workspaceId);
    }

    @PatchMapping("/{workspaceId}")
    WorkspaceResponse rename(
            @CurrentUserId UUID userId, @PathVariable UUID workspaceId, @Valid @RequestBody WorkspaceRequest request) {
        return workspaceService.rename(userId, workspaceId, request.name());
    }

    @DeleteMapping("/{workspaceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@CurrentUserId UUID userId, @PathVariable UUID workspaceId) {
        workspaceService.delete(userId, workspaceId);
    }
}
