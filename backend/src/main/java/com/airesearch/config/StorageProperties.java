package com.airesearch.config;

import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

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
