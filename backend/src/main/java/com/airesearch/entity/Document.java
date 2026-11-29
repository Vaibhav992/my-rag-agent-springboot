package com.airesearch.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "document")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Document {

    private static final int MAX_REASON_LENGTH = 300;

    @Id
    private UUID id;

    private UUID workspaceId;

    private UUID uploadedBy;

    private String fileName;

    private long sizeBytes;

    @Enumerated(EnumType.STRING)
    private DocumentStatus status;

    private String storageKey;

    private String uploadId;

    private long partSize;

    private Integer pageCount;

    private int nextPage;

    private int chunkCount;

    private String failureReason;

    private Instant createdAt;

    private Instant updatedAt;

    public static Document startUpload(
            UUID id,
            UUID workspaceId,
            UUID uploadedBy,
            String fileName,
            long sizeBytes,
            long partSize,
            String storageKey,
            String uploadId) {
        Document document = new Document();
        document.id = id;
        document.workspaceId = workspaceId;
        document.uploadedBy = uploadedBy;
        document.fileName = fileName;
        document.sizeBytes = sizeBytes;
        document.partSize = partSize;
        document.storageKey = storageKey;
        document.uploadId = uploadId;
        document.status = DocumentStatus.UPLOADING;
        document.createdAt = Instant.now();
        document.updatedAt = document.createdAt;
        return document;
    }

    public int partCount() {
        return Math.toIntExact((sizeBytes + partSize - 1) / partSize);
    }

    public boolean isUploading() {
        return status == DocumentStatus.UPLOADING;
    }

    public boolean isReady() {
        return status == DocumentStatus.READY;
    }

    public boolean canResume() {
        return status == DocumentStatus.PAUSED_CREDITS
                || status == DocumentStatus.PAUSED_QUOTA
                || (status == DocumentStatus.FAILED && uploadId == null);
    }

    public void startProcessing() {
        uploadId = null;
        failureReason = null;
        moveTo(DocumentStatus.PROCESSING);
    }

    public void recordProgress(int totalPages, int processedUpTo, int newChunks) {
        pageCount = totalPages;
        nextPage = processedUpTo;
        chunkCount += newChunks;
        moveTo(processedUpTo >= totalPages ? DocumentStatus.READY : DocumentStatus.PROCESSING);
    }

    public void pause(DocumentStatus pausedStatus, String reason) {
        failureReason = abbreviate(reason);
        moveTo(pausedStatus);
    }

    public void fail(String reason) {
        failureReason = abbreviate(reason);
        moveTo(DocumentStatus.FAILED);
    }

    public int progressPercent() {
        if (status == DocumentStatus.READY) {
            return 100;
        }
        return pageCount == null || pageCount == 0 ? 0 : nextPage * 100 / pageCount;
    }

    private void moveTo(DocumentStatus newStatus) {
        status = newStatus;
        updatedAt = Instant.now();
    }

    private String abbreviate(String reason) {
        return reason.substring(0, Math.min(reason.length(), MAX_REASON_LENGTH));
    }

    public enum DocumentStatus {
        UPLOADING,
        PROCESSING,
        READY,
        FAILED,
        PAUSED_CREDITS,
        PAUSED_QUOTA
    }
}
