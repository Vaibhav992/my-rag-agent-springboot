package com.airesearch.service;

import com.airesearch.dto.Embeddings;
import com.airesearch.dto.Passage;
import com.airesearch.dto.TextChunk;
import com.airesearch.entity.Document;
import java.util.List;
import java.util.UUID;

public interface VectorIndexService {

    void store(Document document, List<TextChunk> chunks, Embeddings embeddings);

    List<Passage> search(UUID workspaceId, List<UUID> documentIds, float[] queryVector);

    List<Passage> page(UUID workspaceId, UUID documentId, int page);

    void deleteDocument(UUID documentId);
}
