package com.airesearch.dto;

public record UploadedPart(int partNumber, long size, String etag) {}
