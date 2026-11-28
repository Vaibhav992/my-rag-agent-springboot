package com.airesearch.entity;

import java.util.UUID;

public record Citation(int number, UUID documentId, String fileName, int page, String excerpt, double score) {}
