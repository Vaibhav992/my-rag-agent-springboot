package com.airesearch.service.impl;

import com.airesearch.config.AiProperties;
import com.airesearch.dto.ProviderKey;
import com.airesearch.entity.ApiProvider;
import com.airesearch.entity.KeySource;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.service.ApiKeyService;
import com.airesearch.service.ProviderKeyService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ProviderKeyServiceImpl implements ProviderKeyService {

    private final ApiKeyService apiKeys;
    private final AiProperties properties;

    @Override
    public ProviderKey resolve(UUID userId, ApiProvider provider) {
        return apiKeys.reveal(userId, provider)
                .map(key -> new ProviderKey(key, KeySource.OWN))
                .orElseGet(() -> platform(provider));
    }

    @Override
    public ProviderKey platform(ApiProvider provider) {
        String key = switch (provider) {
            case DEEPSEEK -> properties.deepseek().apiKey();
            case COHERE -> properties.cohere().apiKey();
        };
        if (!StringUtils.hasText(key)) {
            throw new ApplicationException(
                    ErrorCode.SERVICE_UNAVAILABLE, "No platform key is configured, add your own " + provider + " key");
        }
        return new ProviderKey(key, KeySource.PLATFORM);
    }
}
