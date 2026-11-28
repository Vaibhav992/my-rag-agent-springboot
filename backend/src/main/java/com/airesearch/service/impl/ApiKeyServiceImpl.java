package com.airesearch.service.impl;

import com.airesearch.dto.ApiKeyResponse;
import com.airesearch.dto.RewrapResponse;
import com.airesearch.entity.ApiKeySecret;
import com.airesearch.entity.ApiProvider;
import com.airesearch.entity.AuditAction;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.mapper.ApiKeyMapper;
import com.airesearch.repository.ApiKeySecretRepository;
import com.airesearch.service.ApiKeyService;
import com.airesearch.service.AuditService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ApiKeyServiceImpl implements ApiKeyService {

    private static final String TARGET = "api_key";
    private static final int VISIBLE_CHARACTERS = 4;

    private final ApiKeySecretRepository apiKeys;
    private final SecretCipher cipher;
    private final ApiKeyMapper apiKeyMapper;
    private final AuditService audit;

    @Override
    @Transactional(readOnly = true)
    public List<ApiKeyResponse> list(UUID userId) {
        return apiKeys.findByUserIdOrderByProvider(userId).stream()
                .map(apiKeyMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ApiKeyResponse save(UUID userId, ApiProvider provider, String rawKey) {
        ApiKeySecret apiKey = apiKeys.findByUserIdAndProvider(userId, provider)
                .orElseGet(() -> ApiKeySecret.create(userId, provider));

        String lastFour = rawKey.substring(rawKey.length() - VISIBLE_CHARACTERS);
        apiKey.replaceSecret(cipher.encrypt(rawKey, apiKey.encryptionContext()), lastFour);
        ApiKeySecret saved = apiKeys.save(apiKey);

        audit.record(AuditAction.API_KEY_SAVED, userId, TARGET, saved.getId(), details(provider));
        return apiKeyMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void delete(UUID userId, ApiProvider provider) {
        ApiKeySecret apiKey = apiKeys.findByUserIdAndProvider(userId, provider)
                .orElseThrow(() -> new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "API key not found"));

        apiKeys.delete(apiKey);
        audit.record(AuditAction.API_KEY_DELETED, userId, TARGET, apiKey.getId(), details(provider));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> reveal(UUID userId, ApiProvider provider) {
        return apiKeys.findByUserIdAndProvider(userId, provider)
                .map(apiKey -> cipher.decrypt(apiKey.getSecret(), apiKey.encryptionContext()));
    }

    @Override
    @Transactional
    public RewrapResponse rewrapAll(UUID adminId) {
        List<ApiKeySecret> outdated = apiKeys.lockEncryptedWithOtherVersions(cipher.currentVersion());
        outdated.forEach(apiKey -> apiKey.rewrap(cipher.rewrap(apiKey.getSecret(), apiKey.encryptionContext())));

        var details = Map.of("count", String.valueOf(outdated.size()));
        audit.record(AuditAction.API_KEYS_REWRAPPED, adminId, TARGET, null, details);
        return new RewrapResponse(outdated.size(), cipher.currentVersion());
    }

    private Map<String, String> details(ApiProvider provider) {
        return Map.of("provider", provider.name());
    }
}
