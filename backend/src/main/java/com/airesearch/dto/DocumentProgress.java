package com.airesearch.dto;

import com.airesearch.entity.DocumentStatus;
import java.util.UUID;

public record DocumentProgress(
        UUID documentId, String fileName, DocumentStatus status, int progressPercent, int chunkCount) {}
