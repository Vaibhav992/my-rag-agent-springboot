package com.airesearch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record InitiateUploadRequest(
        @NotBlank @Size(max = 255) @Pattern(regexp = "(?i)[^/\\\\\\p{Cntrl}]+\\.pdf") String fileName,

        @Positive long sizeBytes) {}
