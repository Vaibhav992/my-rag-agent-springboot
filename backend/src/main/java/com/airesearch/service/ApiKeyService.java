package com.airesearch.service;

import com.airesearch.dto.ApiKeyResponse;
import com.airesearch.dto.RewrapResponse;
import com.airesearch.entity.ApiProvider;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApiKeyService {

    List<ApiKeyResponse> list(UUID userId);

    ApiKeyResponse save(UUID userId, ApiProvider provider, String rawKey);

    void delete(UUID userId, ApiProvider provider);

    Optional<String> reveal(UUID userId, ApiProvider provider);

    RewrapResponse rewrapAll(UUID adminId);
}
