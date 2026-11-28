package com.airesearch.repository;

import com.airesearch.entity.AiInteraction;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AiInteractionRepository extends JpaRepository<AiInteraction, UUID> {

    Optional<AiInteraction> findByMessageIdAndUserId(UUID messageId, UUID userId);

    @Query("""
            SELECT i FROM AiInteraction i
            WHERE i.reviewLabel IS NULL
              AND (i.outcome = com.airesearch.entity.AnswerStatus.WITHHELD OR i.flaggedAt IS NOT NULL)
            """)
    Page<AiInteraction> findAwaitingReview(Pageable pageable);
}
