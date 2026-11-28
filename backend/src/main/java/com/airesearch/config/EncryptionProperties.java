package com.airesearch.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.encryption")
public record EncryptionProperties(
        @NotBlank String masterKey,

        @Min(1) int keyVersion,

        List<String> previousKeys) {

    public EncryptionProperties {
        previousKeys = previousKeys == null ? List.of() : List.copyOf(previousKeys);
    }

    @Override
    public String toString() {
        return "EncryptionProperties[keyVersion=" + keyVersion + "]";
    }
}
