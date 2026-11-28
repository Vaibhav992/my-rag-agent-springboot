package com.airesearch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SaveApiKeyRequest(
        @NotBlank @Size(min = 16, max = 512) @Pattern(regexp = "[\\x21-\\x7E]+") String apiKey) {

    @Override
    public String toString() {
        return "SaveApiKeyRequest[apiKey=hidden]";
    }
}
