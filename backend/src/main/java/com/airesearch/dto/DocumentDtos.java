package com.airesearch.dto;

import com.airesearch.entity.Document;
import com.airesearch.entity.Document.DocumentStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class DocumentDtos {

    private DocumentDtos() {}

    public record InitiateUploadRequest(
            @NotBlank @Size(max = 255) @Pattern(regexp = "(?i)[^/\\\\\\p{Cntrl}]+\\.pdf") String fileName,

            @Positive long sizeBytes) {}

    public record InitiateUploadResponse(UUID documentId, long partSize, int partCount) {}

    public record PartUrlsRequest(@NotEmpty @Size(max = 100) List<@NotNull @Min(1) Integer> partNumbers) {}

    public record PartUrl(int partNumber, URI url) {}

    public record UploadedPart(int partNumber, long size, String etag) {}

    public record DocumentResponse(
            UUID id,
            String fileName,
            long sizeBytes,
            DocumentStatus status,
            int progressPercent,
            Integer pageCount,
            int chunkCount,
            String failureReason,
            Instant createdAt) {

        public static DocumentResponse from(Document document) {
            return new DocumentResponse(
                    document.getId(),
                    document.getFileName(),
                    document.getSizeBytes(),
                    document.getStatus(),
                    document.progressPercent(),
                    document.getPageCount(),
                    document.getChunkCount(),
                    document.getFailureReason(),
                    document.getCreatedAt());
        }
    }

    public record DownloadResponse(URI url) {}

    public record DocumentProgress(
            UUID documentId, String fileName, DocumentStatus status, int progressPercent, int chunkCount) {}

    public record TextChunk(int page, int index, String text, int tokens) {}

    public record Embeddings(String model, List<float[]> vectors, long tokens) {}

    public enum EmbeddingPurpose {
        DOCUMENT,
        QUERY
    }

    public record Passage(UUID documentId, String fileName, int page, String text, double score) {}

    public record SearchRequestBody(
            @NotBlank @Size(max = 2000) String query,

            @Size(max = 50) List<@NotNull UUID> documentIds) {}
}
