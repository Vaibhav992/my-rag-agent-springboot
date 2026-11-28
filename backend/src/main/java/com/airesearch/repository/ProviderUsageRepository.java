package com.airesearch.repository;

import com.airesearch.entity.ProviderUsage;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProviderUsageRepository extends JpaRepository<ProviderUsage, UUID> {

    Optional<ProviderUsage> findByUserIdAndOperationId(UUID userId, String operationId);
}
