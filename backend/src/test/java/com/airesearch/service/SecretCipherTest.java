package com.airesearch.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.airesearch.config.SecuritySettings.EncryptionProperties;
import com.airesearch.entity.ApiKeySecret.EncryptedSecret;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;

class SecretCipherTest {

    private static final String OLD_KEY = key("old-master-key-old-master-key-00");
    private static final String NEW_KEY = key("new-master-key-new-master-key-00");
    private static final String PLAINTEXT = "sk-test-1234567890abcdef";
    private static final String CONTEXT = "user|DEEPSEEK|record";

    private final SecretCipher cipher = cipher(OLD_KEY, 1);

    @Test
    void decryptsWhatItEncrypted() {
        EncryptedSecret secret = cipher.encrypt(PLAINTEXT, CONTEXT);

        assertThat(cipher.decrypt(secret, CONTEXT)).isEqualTo(PLAINTEXT);
        assertThat(new String(secret.ciphertext(), StandardCharsets.ISO_8859_1)).doesNotContain(PLAINTEXT);
    }

    @Test
    void usesFreshKeysAndNoncesEveryTime() {
        EncryptedSecret first = cipher.encrypt(PLAINTEXT, CONTEXT);
        EncryptedSecret second = cipher.encrypt(PLAINTEXT, CONTEXT);

        assertThat(first.ciphertext()).isNotEqualTo(second.ciphertext());
        assertThat(first.nonce()).isNotEqualTo(second.nonce());
        assertThat(first.wrappedKey()).isNotEqualTo(second.wrappedKey());
    }

    @Test
    void refusesASecretMovedToAnotherOwner() {
        EncryptedSecret secret = cipher.encrypt(PLAINTEXT, CONTEXT);

        assertThatThrownBy(() -> cipher.decrypt(secret, "intruder|DEEPSEEK|record"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void refusesTamperedCiphertext() {
        EncryptedSecret secret = cipher.encrypt(PLAINTEXT, CONTEXT);
        secret.ciphertext()[0] ^= 1;

        assertThatThrownBy(() -> cipher.decrypt(secret, CONTEXT)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rewrapsToANewMasterKeyWithoutTouchingTheCiphertext() {
        EncryptedSecret original = cipher.encrypt(PLAINTEXT, CONTEXT);
        SecretCipher rotating = cipher(NEW_KEY, 2, "1:" + OLD_KEY);

        EncryptedSecret rewrapped = rotating.rewrap(original, CONTEXT);

        assertThat(rewrapped.keyVersion()).isEqualTo(2);
        assertThat(rewrapped.ciphertext()).isEqualTo(original.ciphertext());
        assertThat(cipher(NEW_KEY, 2).decrypt(rewrapped, CONTEXT)).isEqualTo(PLAINTEXT);
    }

    @Test
    void reportsAMissingOldMasterKey() {
        EncryptedSecret secret = cipher.encrypt(PLAINTEXT, CONTEXT);
        SecretCipher withoutOldKey = cipher(NEW_KEY, 2);

        assertThatThrownBy(() -> withoutOldKey.decrypt(secret, CONTEXT)).hasMessageContaining("version 1");
    }

    @Test
    void rejectsAWeakMasterKey() {
        assertThatThrownBy(() -> cipher(key("too-short"), 1)).hasMessageContaining("32 bytes");
    }

    private static SecretCipher cipher(String masterKey, int version, String... previousKeys) {
        return new SecretCipher(new EncryptionProperties(masterKey, version, List.of(previousKeys)));
    }

    private static String key(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }
}
