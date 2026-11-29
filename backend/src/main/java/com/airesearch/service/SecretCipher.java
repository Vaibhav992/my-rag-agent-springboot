package com.airesearch.service;

import com.airesearch.config.SecuritySettings.EncryptionProperties;
import com.airesearch.entity.ApiKeySecret.EncryptedSecret;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class SecretCipher {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String ALGORITHM = "AES";
    private static final int KEY_BYTES = 32;
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecureRandom random = new SecureRandom();
    private final Map<Integer, SecretKey> masterKeys = new HashMap<>();
    private final int currentVersion;

    public SecretCipher(EncryptionProperties properties) {
        currentVersion = properties.keyVersion();
        masterKeys.put(currentVersion, decodeMasterKey(properties.masterKey()));
        properties.previousKeys().forEach(this::addPreviousKey);
    }

    public int currentVersion() {
        return currentVersion;
    }

    public EncryptedSecret encrypt(String plaintext, String context) {
        byte[] dataKey = randomBytes(KEY_BYTES);
        byte[] nonce = randomBytes(NONCE_BYTES);
        byte[] ciphertext = apply(
                Cipher.ENCRYPT_MODE,
                new SecretKeySpec(dataKey, ALGORITHM),
                nonce,
                plaintext.getBytes(StandardCharsets.UTF_8),
                context);

        return wrap(ciphertext, nonce, dataKey, context);
    }

    public String decrypt(EncryptedSecret secret, String context) {
        var dataKey = new SecretKeySpec(unwrapDataKey(secret, context), ALGORITHM);
        byte[] plaintext = apply(Cipher.DECRYPT_MODE, dataKey, secret.nonce(), secret.ciphertext(), context);

        return new String(plaintext, StandardCharsets.UTF_8);
    }

    public EncryptedSecret rewrap(EncryptedSecret secret, String context) {
        byte[] dataKey = unwrapDataKey(secret, context);

        return wrap(secret.ciphertext(), secret.nonce(), dataKey, context);
    }

    private EncryptedSecret wrap(byte[] ciphertext, byte[] nonce, byte[] dataKey, String context) {
        byte[] wrappingNonce = randomBytes(NONCE_BYTES);
        byte[] wrappedKey = apply(
                Cipher.ENCRYPT_MODE, masterKeys.get(currentVersion), wrappingNonce, dataKey, context);

        return new EncryptedSecret(ciphertext, nonce, wrappedKey, wrappingNonce, currentVersion);
    }

    private byte[] unwrapDataKey(EncryptedSecret secret, String context) {
        SecretKey masterKey = masterKeys.get(secret.keyVersion());
        if (masterKey == null) {
            throw new IllegalStateException("No master key configured for version " + secret.keyVersion());
        }

        return apply(Cipher.DECRYPT_MODE, masterKey, secret.wrappedKeyNonce(), secret.wrappedKey(), context);
    }

    private byte[] apply(int mode, SecretKey key, byte[] nonce, byte[] input, String context) {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, nonce));
            cipher.updateAAD(context.getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(input);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Encryption operation failed", exception);
        }
    }

    private void addPreviousKey(String entry) {
        String[] parts = entry.strip().split(":", 2);
        if (parts.length != 2) {
            throw new IllegalStateException("Previous keys must be written as version:base64Key");
        }

        int version = Integer.parseInt(parts[0]);
        if (masterKeys.putIfAbsent(version, decodeMasterKey(parts[1])) != null) {
            throw new IllegalStateException("Master key version " + version + " is configured twice");
        }
    }

    private SecretKey decodeMasterKey(String encoded) {
        byte[] key = Base64.getDecoder().decode(encoded);
        if (key.length != KEY_BYTES) {
            throw new IllegalStateException("A master key must be exactly 32 bytes, Base64 encoded");
        }
        return new SecretKeySpec(key, ALGORITHM);
    }

    private byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        random.nextBytes(bytes);
        return bytes;
    }
}
