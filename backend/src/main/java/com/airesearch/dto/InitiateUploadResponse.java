package com.airesearch.dto;

import java.util.UUID;

public record InitiateUploadResponse(UUID documentId, long partSize, int partCount) {}
