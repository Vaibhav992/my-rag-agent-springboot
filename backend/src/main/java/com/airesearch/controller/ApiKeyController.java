package com.airesearch.controller;

import com.airesearch.dto.BillingDtos.ApiKeyResponse;
import com.airesearch.dto.BillingDtos.SaveApiKeyRequest;
import com.airesearch.entity.ApiKeySecret.ApiProvider;
import com.airesearch.security.CurrentUserId;
import com.airesearch.service.ApiKeyService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/api-keys")
@Tag(name = "API keys")
@RequiredArgsConstructor
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    @GetMapping
    List<ApiKeyResponse> list(@CurrentUserId UUID userId) {
        return apiKeyService.list(userId);
    }

    @PutMapping("/{provider}")
    ApiKeyResponse save(
            @CurrentUserId UUID userId,
            @PathVariable ApiProvider provider,
            @Valid @RequestBody SaveApiKeyRequest request) {
        return apiKeyService.save(userId, provider, request.apiKey());
    }

    @DeleteMapping("/{provider}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@CurrentUserId UUID userId, @PathVariable ApiProvider provider) {
        apiKeyService.delete(userId, provider);
    }
}
