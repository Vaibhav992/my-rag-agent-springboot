package com.airesearch.service.impl;

import com.airesearch.config.RagProperties;
import com.airesearch.dto.DocumentProgress;
import com.airesearch.dto.EmbeddingPurpose;
import com.airesearch.dto.Embeddings;
import com.airesearch.dto.MeteredOperation;
import com.airesearch.dto.ProviderKey;
import com.airesearch.dto.TextChunk;
import com.airesearch.dto.TokenUsage;
import com.airesearch.dto.event.IngestionRequested;
import com.airesearch.dto.event.NotificationRequested;
import com.airesearch.entity.ApiProvider;
import com.airesearch.entity.Document;
import com.airesearch.entity.DocumentStatus;
import com.airesearch.entity.NotificationType;
import com.airesearch.entity.UsageOutcome;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.repository.DocumentRepository;
import com.airesearch.service.EmbeddingService;
import com.airesearch.service.IngestionService;
import com.airesearch.service.LiveEventService;
import com.airesearch.service.MeteringService;
import com.airesearch.service.ObjectStorage;
import com.airesearch.service.OutboxService;
import com.airesearch.service.ProviderKeyService;
import com.airesearch.service.VectorIndexService;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionServiceImpl implements IngestionService {

    private static final String PROGRESS_EVENT = "document-progress";

    private final DocumentRepository documents;
    private final LocalDocumentFiles files;
    private final PdfChunker chunker;
    private final ProviderKeyService providerKeys;
    private final EmbeddingService embeddingService;
    private final VectorIndexService vectorIndex;
    private final MeteringService metering;
    private final ObjectStorage storage;
    private final OutboxService outbox;
    private final LiveEventService liveEvents;
    private final RagProperties properties;
    private final TransactionTemplate transactions;

    @Override
    public void processWindow(UUID documentId, int fromPage) {
        Document document = documents.findById(documentId)
                .filter(candidate -> isExpected(candidate, fromPage))
                .orElse(null);
        if (document == null) {
            return;
        }

        PdfChunker.Window window;
        try {
            window = chunker.read(files.fetch(document), fromPage);
        } catch (IOException exception) {
            log.warn("Document {} could not be read", documentId, exception);
            fail(documentId, "The PDF could not be read. It may be damaged or password protected");
            return;
        }

        if (window.totalPages() > properties.ingestion().maxPages()) {
            fail(documentId, "The document has more than " + properties.ingestion().maxPages() + " pages");
            return;
        }
        boolean lastWindow = window.processedUpTo() >= window.totalPages();
        if (lastWindow && document.getChunkCount() + window.chunks().size() == 0) {
            fail(documentId, "No text was found. Scanned documents are not supported");
            return;
        }
        index(document, fromPage, window);
    }

    @Override
    public void markFailed(UUID documentId) {
        fail(documentId, "Processing failed repeatedly. You can resume it later");
    }

    @Override
    public void cleanUp(UUID documentId, String storageKey, String uploadId) {
        if (uploadId != null) {
            storage.abortMultipartUpload(storageKey, uploadId);
        }
        storage.delete(storageKey);
        vectorIndex.deleteDocument(documentId);
        files.evict(documentId);
    }

    private void index(Document document, int fromPage, PdfChunker.Window window) {
        List<TextChunk> chunks = window.chunks();
        if (chunks.isEmpty()) {
            advance(document.getId(), fromPage, window, null, null);
            return;
        }

        MeteredOperation operation = null;
        try {
            ProviderKey key = providerKeys.resolve(document.getUploadedBy(), ApiProvider.COHERE);
            long estimatedTokens = chunks.stream().mapToLong(TextChunk::tokens).sum();
            var planned = new MeteredOperation(
                    document.getUploadedBy(),
                    "ingest:" + document.getId() + ":" + fromPage + ":" + UUID.randomUUID(),
                    embeddingService.model(EmbeddingPurpose.DOCUMENT),
                    key.source(),
                    new TokenUsage(estimatedTokens, 0));

            metering.begin(planned);
            operation = planned;

            Embeddings embeddings = embeddingService.embed(
                    key, chunks.stream().map(TextChunk::text).toList(), EmbeddingPurpose.DOCUMENT);
            vectorIndex.store(document, chunks, embeddings);
            advance(document.getId(), fromPage, window, operation, new TokenUsage(embeddings.tokens(), 0));
        } catch (ApplicationException exception) {
            abandon(operation);
            handle(document.getId(), exception);
        } catch (RuntimeException exception) {
            abandon(operation);
            throw exception;
        }
    }

    private void advance(
            UUID documentId, int fromPage, PdfChunker.Window window, MeteredOperation operation, TokenUsage usage) {
        Document updated = transactions.execute(status -> {
            Document current = documents.lock(documentId).orElse(null);
            if (current == null || !isExpected(current, fromPage)) {
                return null;
            }
            if (operation != null) {
                metering.complete(operation, usage, UsageOutcome.DELIVERED);
            }
            current.recordProgress(window.totalPages(), window.processedUpTo(), window.chunks().size());

            if (current.isReady()) {
                notifyOwner(current, NotificationType.DOCUMENT_READY, "Your document is ready",
                        current.getFileName() + " is processed. You can chat with it now.");
            } else {
                outbox.append(new IngestionRequested(documentId, window.processedUpTo()));
            }
            return current;
        });

        if (updated == null) {
            abandon(operation);
            if (!documents.existsById(documentId)) {
                vectorIndex.deleteDocument(documentId);
            }
            return;
        }
        if (updated.isReady()) {
            files.evict(documentId);
        }
        publishProgress(updated);
    }

    private void handle(UUID documentId, ApplicationException exception) {
        ErrorCode code = exception.errorCode();

        if (code == ErrorCode.INSUFFICIENT_CREDITS) {
            pause(documentId, DocumentStatus.PAUSED_CREDITS, exception.getMessage());
        } else if (code == ErrorCode.BUDGET_EXCEEDED || code == ErrorCode.PROVIDER_LIMIT) {
            pause(documentId, DocumentStatus.PAUSED_QUOTA, exception.getMessage());
        } else if (code == ErrorCode.PROVIDER_REJECTED) {
            fail(documentId, exception.getMessage());
        } else {
            throw exception;
        }
    }

    private void pause(UUID documentId, DocumentStatus status, String reason) {
        stop(documentId, document -> document.pause(status, reason), NotificationType.DOCUMENT_PAUSED,
                "Processing is paused", reason);
    }

    private void fail(UUID documentId, String reason) {
        stop(documentId, document -> document.fail(reason), NotificationType.DOCUMENT_FAILED,
                "Processing failed", reason);
    }

    private void stop(
            UUID documentId,
            java.util.function.Consumer<Document> change,
            NotificationType type,
            String title,
            String reason) {
        Document stopped = transactions.execute(status -> documents.lock(documentId)
                .filter(document -> document.getStatus() == DocumentStatus.PROCESSING)
                .map(document -> {
                    change.accept(document);
                    notifyOwner(document, type, title, document.getFileName() + ": " + reason);
                    return document;
                })
                .orElse(null));

        if (stopped != null) {
            publishProgress(stopped);
        }
    }

    private void abandon(MeteredOperation operation) {
        if (operation != null) {
            metering.complete(operation, TokenUsage.NONE, UsageOutcome.FAILED);
        }
    }

    private void notifyOwner(Document document, NotificationType type, String title, String message) {
        outbox.append(new NotificationRequested(
                document.getUploadedBy(), type, title, message, document.getId()));
    }

    private void publishProgress(Document document) {
        liveEvents.publish(document.getUploadedBy(), PROGRESS_EVENT, new DocumentProgress(
                document.getId(),
                document.getFileName(),
                document.getStatus(),
                document.progressPercent(),
                document.getChunkCount()));
    }

    private boolean isExpected(Document document, int fromPage) {
        return document.getStatus() == DocumentStatus.PROCESSING && document.getNextPage() == fromPage;
    }
}
