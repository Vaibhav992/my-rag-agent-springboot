package com.airesearch.service;

import com.airesearch.dto.DocumentResponse;
import com.airesearch.dto.DownloadResponse;
import com.airesearch.dto.InitiateUploadRequest;
import com.airesearch.dto.InitiateUploadResponse;
import com.airesearch.dto.PartUrl;
import com.airesearch.dto.UploadedPart;
import java.util.List;
import java.util.UUID;

public interface DocumentService {

    InitiateUploadResponse initiateUpload(UUID userId, UUID workspaceId, InitiateUploadRequest request);

    List<PartUrl> partUrls(UUID userId, UUID workspaceId, UUID documentId, List<Integer> partNumbers);

    List<UploadedPart> uploadedParts(UUID userId, UUID workspaceId, UUID documentId);

    DocumentResponse completeUpload(UUID userId, UUID workspaceId, UUID documentId);

    List<DocumentResponse> list(UUID userId, UUID workspaceId);

    DocumentResponse get(UUID userId, UUID workspaceId, UUID documentId);

    DownloadResponse downloadUrl(UUID userId, UUID workspaceId, UUID documentId);

    DocumentResponse resume(UUID userId, UUID workspaceId, UUID documentId);

    void delete(UUID userId, UUID workspaceId, UUID documentId);

    List<UUID> readyDocumentIds(UUID userId, UUID workspaceId, List<UUID> requested);

    int abortStaleUploads();
}
