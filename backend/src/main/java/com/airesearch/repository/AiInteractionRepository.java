package com.airesearch.repository;

import com.airesearch.entity.AiInteraction;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiInteractionRepository extends JpaRepository<AiInteraction, UUID> {

    Optional<AiInteraction> findByMessageIdAndUserId(UUID messageId, UUID userId);
}
