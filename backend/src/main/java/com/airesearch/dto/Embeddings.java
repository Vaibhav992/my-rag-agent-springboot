package com.airesearch.dto;

import java.util.List;

public record Embeddings(String model, List<float[]> vectors, long tokens) {}
