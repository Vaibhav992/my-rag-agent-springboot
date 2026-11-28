package com.airesearch.dto;

import java.util.UUID;

public record Passage(UUID documentId, String fileName, int page, String text, double score) {}
