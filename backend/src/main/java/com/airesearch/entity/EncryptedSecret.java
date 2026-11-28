package com.airesearch.entity;

import jakarta.persistence.Embeddable;

@Embeddable
public record EncryptedSecret(
        byte[] ciphertext,
        byte[] nonce,
        byte[] wrappedKey,
        byte[] wrappedKeyNonce,
        int keyVersion) {}
