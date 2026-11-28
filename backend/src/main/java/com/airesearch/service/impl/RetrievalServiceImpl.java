package com.airesearch.service.impl;

import com.airesearch.config.RagProperties;
import com.airesearch.dto.EmbeddingPurpose;
import com.airesearch.dto.Passage;
import com.airesearch.dto.ProviderKey;
import com.airesearch.entity.ApiProvider;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.service.DocumentService;
import com.airesearch.service.EmbeddingService;
import com.airesearch.service.ProviderKeyService;
import com.airesearch.service.RateLimitService;
import com.airesearch.service.RetrievalService;
import com.airesearch.service.VectorIndexService;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RetrievalServiceImpl implements RetrievalService {

    private final DocumentService documents;
    private final ProviderKeyService providerKeys;
    private final EmbeddingService embeddings;
    private final VectorIndexService vectorIndex;
    private final RateLimitService rateLimits;
    private final RagProperties properties;

    @Override
    public List<Passage> search(UUID userId, UUID workspaceId, List<UUID> documentIds, String query) {
        int limit = properties.retrieval().searchesPerMinute();
        if (rateLimits.tryConsume("search:" + userId, limit, Duration.ofMinutes(1)).isPresent()) {
            throw new ApplicationException(ErrorCode.RATE_LIMITED, "Too many searches, try again shortly");
        }
        return retrieve(userId, workspaceId, documentIds, query);
    }

    @Override
    public List<Passage> retrieve(UUID userId, UUID workspaceId, List<UUID> documentIds, String query) {
        List<UUID> searchable = documents.readyDocumentIds(userId, workspaceId, documentIds);
        if (searchable.isEmpty()) {
            return List.of();
        }

        ProviderKey key = providerKeys.resolve(userId, ApiProvider.COHERE);
        float[] vector = embeddings.embed(key, List.of(query), EmbeddingPurpose.QUERY)
                .vectors()
                .getFirst();

        return vectorIndex.search(workspaceId, searchable, vector);
    }
}
