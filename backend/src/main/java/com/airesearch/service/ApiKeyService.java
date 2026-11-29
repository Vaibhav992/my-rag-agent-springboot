package com.airesearch.service;

import com.airesearch.config.AiSettings.AiProperties;
import com.airesearch.dto.AdminDtos.RewrapResponse;
import com.airesearch.dto.BillingDtos.ApiKeyResponse;
import com.airesearch.dto.BillingDtos.ProviderKey;
import com.airesearch.entity.ApiKeySecret;
import com.airesearch.entity.ApiKeySecret.ApiProvider;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.ProviderUsage.KeySource;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.repository.ApiKeySecretRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private static final String TARGET = "api_key";
    private static final int VISIBLE_CHARACTERS = 4;

    private final ApiKeySecretRepository apiKeys;
    private final SecretCipher cipher;
    private final AuditService audit;
    private final AiProperties aiProperties;

    @Transactional(readOnly = true)
    public List<ApiKeyResponse> list(UUID userId) {
        return apiKeys.findByUserIdOrderByProvider(userId).stream()
                .map(ApiKeyResponse::from)
                .toList();
    }

    @Transactional
    public ApiKeyResponse save(UUID userId, ApiProvider provider, String rawKey) {
        ApiKeySecret apiKey = apiKeys.findByUserIdAndProvider(userId, provider)
                .orElseGet(() -> ApiKeySecret.create(userId, provider));

        String lastFour = rawKey.substring(rawKey.length() - VISIBLE_CHARACTERS);
        apiKey.replaceSecret(cipher.encrypt(rawKey, apiKey.encryptionContext()), lastFour);
        ApiKeySecret saved = apiKeys.save(apiKey);

        audit.record(AuditAction.API_KEY_SAVED, userId, TARGET, saved.getId(), details(provider));
        return ApiKeyResponse.from(saved);
    }

    @Transactional
    public void delete(UUID userId, ApiProvider provider) {
        ApiKeySecret apiKey = apiKeys.findByUserIdAndProvider(userId, provider)
                .orElseThrow(() -> new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "API key not found"));

        apiKeys.delete(apiKey);
        audit.record(AuditAction.API_KEY_DELETED, userId, TARGET, apiKey.getId(), details(provider));
    }

    @Transactional(readOnly = true)
    public Optional<String> reveal(UUID userId, ApiProvider provider) {
        return apiKeys.findByUserIdAndProvider(userId, provider)
                .map(apiKey -> cipher.decrypt(apiKey.getSecret(), apiKey.encryptionContext()));
    }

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

    public ProviderKey resolve(UUID userId, ApiProvider provider) {
        return reveal(userId, provider)
                .map(key -> new ProviderKey(key, KeySource.OWN))
                .orElseGet(() -> platform(provider));
    }

    public ProviderKey platform(ApiProvider provider) {
        String key = switch (provider) {
            case DEEPSEEK -> aiProperties.deepseek().apiKey();
            case COHERE -> aiProperties.cohere().apiKey();
        };
        if (!StringUtils.hasText(key)) {
            throw new ApplicationException(
                    ErrorCode.SERVICE_UNAVAILABLE, "No platform key is configured, add your own " + provider + " key");
        }
        return new ProviderKey(key, KeySource.PLATFORM);
    }
}
