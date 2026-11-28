package com.airesearch.service;

import com.airesearch.dto.Passage;
import java.util.List;
import java.util.UUID;

public interface RetrievalService {

    List<Passage> search(UUID userId, UUID workspaceId, List<UUID> documentIds, String query);

    List<Passage> retrieve(UUID userId, UUID workspaceId, List<UUID> documentIds, String query);
}
