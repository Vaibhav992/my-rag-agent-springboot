package com.airesearch.service.impl;

import com.airesearch.config.RagProperties;
import com.airesearch.dto.Embeddings;
import com.airesearch.dto.Passage;
import com.airesearch.dto.TextChunk;
import com.airesearch.entity.Document;
import com.airesearch.service.VectorIndexService;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.vectorstore.EmbeddedDocument;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VectorIndexServiceImpl implements VectorIndexService {

    private static final String WORKSPACE_ID = "workspaceId";
    private static final String DOCUMENT_ID = "documentId";
    private static final String FILE_NAME = "fileName";
    private static final String PAGE = "page";

    private final VectorStore vectorStore;
    private final JdbcClient jdbcClient;
    private final RagProperties properties;

    @Override
    public void store(Document document, List<TextChunk> chunks, Embeddings embeddings) {
        List<EmbeddedDocument> rows = new ArrayList<>(chunks.size());

        for (int i = 0; i < chunks.size(); i++) {
            TextChunk chunk = chunks.get(i);
            Map<String, Object> metadata = Map.of(
                    WORKSPACE_ID, document.getWorkspaceId().toString(),
                    DOCUMENT_ID, document.getId().toString(),
                    FILE_NAME, document.getFileName(),
                    PAGE, chunk.page(),
                    "embeddingModel", embeddings.model());
            var row = new org.springframework.ai.document.Document(
                    chunkId(document.getId(), chunk), chunk.text(), metadata);

            rows.add(new EmbeddedDocument(row, embeddings.vectors().get(i)));
        }
        vectorStore.upsert(rows);
    }

    @Override
    public List<Passage> search(UUID workspaceId, List<UUID> documentIds, float[] queryVector) {
        if (documentIds.isEmpty()) {
            return List.of();
        }
        var filter = new FilterExpressionBuilder();
        List<Object> allowed = documentIds.stream()
                .<Object>map(UUID::toString)
                .toList();
        var request = SearchRequest.builder()
                .topK(properties.retrieval().topK())
                .similarityThreshold(properties.retrieval().similarityThreshold())
                .filterExpression(filter.and(
                        filter.eq(WORKSPACE_ID, workspaceId.toString()),
                        filter.in(DOCUMENT_ID, allowed))
                        .build())
                .build();

        return vectorStore.similaritySearch(queryVector, request).stream()
                .map(this::toPassage)
                .toList();
    }

    @Override
    public List<Passage> page(UUID workspaceId, UUID documentId, int page) {
        return jdbcClient.sql("""
                SELECT content, metadata ->> 'fileName' AS file_name
                FROM vector_store
                WHERE metadata ->> 'workspaceId' = :workspaceId
                  AND metadata ->> 'documentId' = :documentId
                  AND (metadata ->> 'page')::int = :page
                LIMIT 20
                """)
                .param("workspaceId", workspaceId.toString())
                .param("documentId", documentId.toString())
                .param("page", page)
                .query((row, number) -> new Passage(
                        documentId, row.getString("file_name"), page, row.getString("content"), 1.0))
                .list();
    }

    @Override
    public void deleteDocument(UUID documentId) {
        jdbcClient.sql("DELETE FROM vector_store WHERE metadata ->> 'documentId' = :documentId")
                .param("documentId", documentId.toString())
                .update();
    }

    private Passage toPassage(org.springframework.ai.document.Document row) {
        Map<String, Object> metadata = row.getMetadata();

        return new Passage(
                UUID.fromString((String) metadata.get(DOCUMENT_ID)),
                (String) metadata.get(FILE_NAME),
                ((Number) metadata.get(PAGE)).intValue(),
                row.getText(),
                row.getScore() == null ? 0 : row.getScore());
    }

    private String chunkId(UUID documentId, TextChunk chunk) {
        String key = documentId + ":" + chunk.page() + ":" + chunk.index();

        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
    }
}
