package com.airesearch.service;

import com.airesearch.dto.EmbeddingPurpose;
import com.airesearch.dto.Embeddings;
import com.airesearch.dto.ProviderKey;
import java.util.List;

public interface EmbeddingService {

    String model(EmbeddingPurpose purpose);

    Embeddings embed(ProviderKey key, List<String> texts, EmbeddingPurpose purpose);
}
