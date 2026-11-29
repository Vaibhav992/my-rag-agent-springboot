package com.airesearch.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

public final class StorageSettings {

    private StorageSettings() {}

    @Validated
    @ConfigurationProperties("app.storage")
    public record StorageProperties(
            @NotBlank String endpoint,

            @NotBlank String region,

            @NotBlank String bucket,

            @NotBlank String rootFolder,

            @NotBlank String accessKeyId,

            @NotBlank String secretAccessKey) {

        public URI endpointUri() {
            return URI.create(endpoint);
        }

        @Override
        public String toString() {
            return "StorageProperties[endpoint=" + endpoint + ", bucket=" + bucket + "]";
        }
    }

    @Validated
    @ConfigurationProperties("app.upload")
    public record UploadProperties(
            @NotNull DataSize maxFileSize,

            @NotNull DataSize partSize,

            @NotNull DataSize workspaceQuota,

            @NotNull Duration urlTtl,

            @NotNull Duration staleAfter) {}
}
