package com.airesearch.config;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.upload")
public record UploadProperties(
        @NotNull DataSize maxFileSize,

        @NotNull DataSize partSize,

        @NotNull DataSize workspaceQuota,

        @NotNull Duration urlTtl,

        @NotNull Duration staleAfter) {}
