package com.airesearch.repository;

import com.airesearch.entity.ApiKeySecret;
import com.airesearch.entity.ApiKeySecret.ApiProvider;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ApiKeySecretRepository extends JpaRepository<ApiKeySecret, UUID> {

    List<ApiKeySecret> findByUserIdOrderByProvider(UUID userId);

    Optional<ApiKeySecret> findByUserIdAndProvider(UUID userId, ApiProvider provider);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT k FROM ApiKeySecret k WHERE k.secret.keyVersion <> :currentVersion")
    List<ApiKeySecret> lockEncryptedWithOtherVersions(int currentVersion);
}
