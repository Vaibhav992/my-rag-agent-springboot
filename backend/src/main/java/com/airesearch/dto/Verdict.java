package com.airesearch.dto;

public record Verdict(double supported, double relevant, double cited, TokenUsage usage, String verifier) {

    public double confidence() {
        return Math.min(supported, Math.min(relevant, cited));
    }
}
