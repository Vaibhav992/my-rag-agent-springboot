package com.airesearch.dto;

import com.airesearch.entity.KeySource;

public record ProviderKey(String apiKey, KeySource source) {

    @Override
    public String toString() {
        return "ProviderKey[source=" + source + "]";
    }
}
