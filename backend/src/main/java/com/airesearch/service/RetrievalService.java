package com.airesearch.service;

import com.airesearch.config.AiSettings.RagProperties;
import com.airesearch.dto.BillingDtos.ProviderKey;
import com.airesearch.dto.DocumentDtos.EmbeddingPurpose;
import com.airesearch.dto.DocumentDtos.Passage;
import com.airesearch.entity.ApiKeySecret.ApiProvider;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RetrievalService {

    private final DocumentService documents;
    private final ApiKeyService providerKeys;
    private final EmbeddingService embeddings;
    private final VectorIndexService vectorIndex;
    private final KeywordIndexService keywordIndex;
    private final RateLimitService rateLimits;
    private final RagProperties properties;

    public List<Passage> search(UUID userId, UUID workspaceId, List<UUID> documentIds, String query) {
        int limit = properties.retrieval().searchesPerMinute();
        if (rateLimits.tryConsume("search:" + userId, limit, Duration.ofMinutes(1)).isPresent()) {
            throw new ApplicationException(ErrorCode.RATE_LIMITED, "Too many searches, try again shortly");
        }
        return retrieve(userId, workspaceId, documentIds, query);
    }

    public List<Passage> retrieve(UUID userId, UUID workspaceId, List<UUID> documentIds, String query) {
        List<UUID> searchable = documents.readyDocumentIds(userId, workspaceId, documentIds);
        if (searchable.isEmpty()) {
            return List.of();
        }

        ProviderKey key = providerKeys.resolve(userId, ApiProvider.COHERE);
        float[] vector = embeddings.embed(key, List.of(query), EmbeddingPurpose.QUERY)
                .vectors()
                .getFirst();

        var settings = properties.retrieval();
        List<Passage> byMeaning = vectorIndex.search(workspaceId, searchable, vector, settings.candidates());
        List<KeywordIndexService.Match> byKeywords = keywordIndex.search(workspaceId, searchable, query,
                settings.candidates());

        boolean closeInMeaning = byMeaning.stream()
                .anyMatch(passage -> passage.score() >= settings.similarityThreshold());
        boolean sharesWords = byKeywords.stream().anyMatch(KeywordIndexService.Match::isStrong);
        if (!closeInMeaning && !sharesWords) {
            return List.of();
        }

        List<Passage> keywordPassages = byKeywords.stream()
                .map(KeywordIndexService.Match::passage)
                .toList();
        return PassageRanking.fuse(byMeaning, keywordPassages, settings.topK());
    }
}
