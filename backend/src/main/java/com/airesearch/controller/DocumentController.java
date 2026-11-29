package com.airesearch.controller;

import com.airesearch.dto.DocumentDtos.DocumentResponse;
import com.airesearch.dto.DocumentDtos.DownloadResponse;
import com.airesearch.dto.DocumentDtos.InitiateUploadRequest;
import com.airesearch.dto.DocumentDtos.InitiateUploadResponse;
import com.airesearch.dto.DocumentDtos.PartUrl;
import com.airesearch.dto.DocumentDtos.PartUrlsRequest;
import com.airesearch.dto.DocumentDtos.UploadedPart;
import com.airesearch.security.CurrentUserId;
import com.airesearch.service.DocumentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspaces/{workspaceId}/documents")
@Tag(name = "Documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    InitiateUploadResponse initiate(
            @CurrentUserId UUID userId,
            @PathVariable UUID workspaceId,
            @Valid @RequestBody InitiateUploadRequest request) {
        return documentService.initiateUpload(userId, workspaceId, request);
    }

    @PostMapping("/{documentId}/part-urls")
    List<PartUrl> partUrls(
            @CurrentUserId UUID userId,
            @PathVariable UUID workspaceId,
            @PathVariable UUID documentId,
            @Valid @RequestBody PartUrlsRequest request) {
        return documentService.partUrls(userId, workspaceId, documentId, request.partNumbers());
    }

    @GetMapping("/{documentId}/parts")
    List<UploadedPart> parts(
            @CurrentUserId UUID userId, @PathVariable UUID workspaceId, @PathVariable UUID documentId) {
        return documentService.uploadedParts(userId, workspaceId, documentId);
    }

    @PostMapping("/{documentId}/complete")
    DocumentResponse complete(
            @CurrentUserId UUID userId, @PathVariable UUID workspaceId, @PathVariable UUID documentId) {
        return documentService.completeUpload(userId, workspaceId, documentId);
    }

    @GetMapping
    List<DocumentResponse> list(@CurrentUserId UUID userId, @PathVariable UUID workspaceId) {
        return documentService.list(userId, workspaceId);
    }

    @GetMapping("/{documentId}")
    DocumentResponse get(
            @CurrentUserId UUID userId, @PathVariable UUID workspaceId, @PathVariable UUID documentId) {
        return documentService.get(userId, workspaceId, documentId);
    }

    @GetMapping("/{documentId}/download-url")
    DownloadResponse downloadUrl(
            @CurrentUserId UUID userId, @PathVariable UUID workspaceId, @PathVariable UUID documentId) {
        return documentService.downloadUrl(userId, workspaceId, documentId);
    }

    @PostMapping("/{documentId}/resume")
    DocumentResponse resume(
            @CurrentUserId UUID userId, @PathVariable UUID workspaceId, @PathVariable UUID documentId) {
        return documentService.resume(userId, workspaceId, documentId);
    }

    @DeleteMapping("/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@CurrentUserId UUID userId, @PathVariable UUID workspaceId, @PathVariable UUID documentId) {
        documentService.delete(userId, workspaceId, documentId);
    }
}
