package com.airesearch.service.impl;

import com.airesearch.config.StorageProperties;
import com.airesearch.config.UploadProperties;
import com.airesearch.dto.DocumentResponse;
import com.airesearch.dto.DownloadResponse;
import com.airesearch.dto.InitiateUploadRequest;
import com.airesearch.dto.InitiateUploadResponse;
import com.airesearch.dto.PartUrl;
import com.airesearch.dto.UploadedPart;
import com.airesearch.dto.event.DocumentDeleted;
import com.airesearch.dto.event.IngestionRequested;
import com.airesearch.dto.event.WorkspaceDeleting;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.Document;
import com.airesearch.entity.DocumentStatus;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.mapper.DocumentMapper;
import com.airesearch.repository.DocumentRepository;
import com.airesearch.service.AuditService;
import com.airesearch.service.DocumentService;
import com.airesearch.service.ObjectStorage;
import com.airesearch.service.OutboxService;
import com.airesearch.service.WorkspaceService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private static final String TARGET = "document";
    private static final String CONTENT_TYPE = "application/pdf";
    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final int MAX_PARTS = 10_000;

    private final DocumentRepository documents;
    private final WorkspaceService workspaces;
    private final ObjectStorage storage;
    private final DocumentMapper documentMapper;
    private final OutboxService outbox;
    private final AuditService audit;
    private final UploadProperties uploads;
    private final StorageProperties storageProperties;
    private final TransactionTemplate transactions;

    @Override
    public InitiateUploadResponse initiateUpload(UUID userId, UUID workspaceId, InitiateUploadRequest request) {
        workspaces.requireMember(userId, workspaceId);
        requireWithinLimits(workspaceId, request.sizeBytes());

        UUID documentId = UUID.randomUUID();
        String key = storageKey(workspaceId, documentId);
        String uploadId = storage.startMultipartUpload(key, CONTENT_TYPE);
        long partSize = partSizeFor(request.sizeBytes());

        Document document = transactions.execute(status -> {
            audit.record(AuditAction.UPLOAD_STARTED, userId, TARGET, documentId, Map.of());
            return documents.save(Document.startUpload(
                    documentId,
                    workspaceId,
                    userId,
                    request.fileName().strip(),
                    request.sizeBytes(),
                    partSize,
                    key,
                    uploadId));
        });

        return new InitiateUploadResponse(documentId, partSize, document.partCount());
    }

    @Override
    public List<PartUrl> partUrls(UUID userId, UUID workspaceId, UUID documentId, List<Integer> partNumbers) {
        Document document = requireUploading(userId, workspaceId, documentId);
        if (partNumbers.stream().anyMatch(number -> number > document.partCount())) {
            throw new ApplicationException(ErrorCode.VALIDATION_FAILED, "Part number is out of range");
        }

        return partNumbers.stream()
                .map(number -> new PartUrl(number, storage.presignPartUpload(
                        document.getStorageKey(), document.getUploadId(), number, uploads.urlTtl())))
                .toList();
    }

    @Override
    public List<UploadedPart> uploadedParts(UUID userId, UUID workspaceId, UUID documentId) {
        Document document = requireUploading(userId, workspaceId, documentId);

        return storage.uploadedParts(document.getStorageKey(), document.getUploadId());
    }

    @Override
    public DocumentResponse completeUpload(UUID userId, UUID workspaceId, UUID documentId) {
        Document document = requireUploading(userId, workspaceId, documentId);
        List<UploadedPart> parts = storage.uploadedParts(document.getStorageKey(), document.getUploadId());

        if (parts.size() != document.partCount()) {
            throw new ApplicationException(
                    ErrorCode.BUSINESS_RULE_VIOLATED,
                    "Uploaded " + parts.size() + " of " + document.partCount() + " parts");
        }
        storage.completeMultipartUpload(document.getStorageKey(), document.getUploadId(), parts);
        String problem = inspect(document);

        Document updated = transactions.execute(status -> {
            Document current = documents.lock(documentId).orElseThrow(this::notFound);
            if (problem == null) {
                current.startProcessing();
                outbox.append(new IngestionRequested(documentId, 0));
                audit.record(AuditAction.UPLOAD_COMPLETED, userId, TARGET, documentId, Map.of());
            } else {
                current.fail(problem);
            }
            return current;
        });

        if (problem != null) {
            storage.delete(document.getStorageKey());
            throw new ApplicationException(ErrorCode.BUSINESS_RULE_VIOLATED, problem);
        }
        return documentMapper.toResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> list(UUID userId, UUID workspaceId) {
        workspaces.requireMember(userId, workspaceId);

        return documents.findByWorkspaceIdOrderByCreatedAtDesc(workspaceId).stream()
                .map(documentMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentResponse get(UUID userId, UUID workspaceId, UUID documentId) {
        return documentMapper.toResponse(require(userId, workspaceId, documentId));
    }

    @Override
    public DownloadResponse downloadUrl(UUID userId, UUID workspaceId, UUID documentId) {
        Document document = require(userId, workspaceId, documentId);
        if (document.isUploading() || document.getStatus() == DocumentStatus.FAILED) {
            throw new ApplicationException(ErrorCode.BUSINESS_RULE_VIOLATED, "The file is not available");
        }

        return new DownloadResponse(
                storage.presignDownload(document.getStorageKey(), document.getFileName(), uploads.urlTtl()));
    }

    @Override
    @Transactional
    public DocumentResponse resume(UUID userId, UUID workspaceId, UUID documentId) {
        require(userId, workspaceId, documentId);
        Document document = documents.lock(documentId).orElseThrow(this::notFound);

        if (!document.canResume()) {
            throw new ApplicationException(ErrorCode.BUSINESS_RULE_VIOLATED, "This document cannot be resumed");
        }
        document.startProcessing();
        outbox.append(new IngestionRequested(documentId, document.getNextPage()));

        return documentMapper.toResponse(document);
    }

    @Override
    @Transactional
    public void delete(UUID userId, UUID workspaceId, UUID documentId) {
        Document document = require(userId, workspaceId, documentId);

        remove(document);
        audit.record(AuditAction.DOCUMENT_DELETED, userId, TARGET, documentId, Map.of());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> readyDocumentIds(UUID userId, UUID workspaceId, List<UUID> requested) {
        workspaces.requireMember(userId, workspaceId);

        if (requested == null || requested.isEmpty()) {
            return documents.findByWorkspaceIdAndStatus(workspaceId, DocumentStatus.READY).stream()
                    .map(Document::getId)
                    .toList();
        }
        List<Document> found = documents.findByWorkspaceIdAndIdIn(workspaceId, requested);
        if (found.size() != requested.stream().distinct().count()) {
            throw notFound();
        }
        return found.stream()
                .filter(Document::isReady)
                .map(Document::getId)
                .toList();
    }

    @Override
    public int abortStaleUploads() {
        List<Document> stale = documents.findTop50ByStatusAndCreatedAtBefore(
                DocumentStatus.UPLOADING, Instant.now().minus(uploads.staleAfter()));

        stale.forEach(document -> transactions.executeWithoutResult(status -> documents.lock(document.getId())
                .filter(Document::isUploading)
                .ifPresent(this::remove)));
        return stale.size();
    }

    @EventListener
    void onWorkspaceDeleting(WorkspaceDeleting event) {
        documents.findByWorkspaceIdOrderByCreatedAtDesc(event.workspaceId()).forEach(this::remove);
    }

    private void remove(Document document) {
        outbox.append(new DocumentDeleted(document.getId(), document.getStorageKey(), document.getUploadId()));
        documents.delete(document);
    }

    private Document require(UUID userId, UUID workspaceId, UUID documentId) {
        workspaces.requireMember(userId, workspaceId);

        return documents.findByIdAndWorkspaceId(documentId, workspaceId).orElseThrow(this::notFound);
    }

    private Document requireUploading(UUID userId, UUID workspaceId, UUID documentId) {
        Document document = require(userId, workspaceId, documentId);
        if (!document.isUploading()) {
            throw new ApplicationException(ErrorCode.CONFLICT, "This upload has already finished");
        }
        return document;
    }

    private void requireWithinLimits(UUID workspaceId, long sizeBytes) {
        if (sizeBytes > uploads.maxFileSize().toBytes()) {
            throw new ApplicationException(
                    ErrorCode.BUSINESS_RULE_VIOLATED,
                    "Files can be at most " + uploads.maxFileSize().toMegabytes() + " MB");
        }
        if (documents.storedBytes(workspaceId) + sizeBytes > uploads.workspaceQuota().toBytes()) {
            throw new ApplicationException(ErrorCode.BUSINESS_RULE_VIOLATED, "The workspace storage quota is full");
        }
    }

    private long partSizeFor(long sizeBytes) {
        long smallestAllowed = (sizeBytes + MAX_PARTS - 1) / MAX_PARTS;

        return Math.max(uploads.partSize().toBytes(), smallestAllowed);
    }

    private String inspect(Document document) {
        if (storage.size(document.getStorageKey()) != document.getSizeBytes()) {
            return "The uploaded size does not match the declared size";
        }
        byte[] start = storage.readFirstBytes(document.getStorageKey(), PDF_SIGNATURE.length);

        return Arrays.equals(start, PDF_SIGNATURE) ? null : "The file is not a PDF";
    }

    private String storageKey(UUID workspaceId, UUID documentId) {
        return "%s/workspaces/%s/documents/%s/source.pdf"
                .formatted(storageProperties.rootFolder(), workspaceId, documentId);
    }

    private ApplicationException notFound() {
        return new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "Document not found");
    }
}
