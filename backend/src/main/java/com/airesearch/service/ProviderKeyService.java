package com.airesearch.service;

import com.airesearch.dto.ProviderKey;
import com.airesearch.entity.ApiProvider;
import java.util.UUID;

public interface ProviderKeyService {

    ProviderKey resolve(UUID userId, ApiProvider provider);

    ProviderKey platform(ApiProvider provider);
}
