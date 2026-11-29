package com.airesearch.repository;

import com.airesearch.entity.Document;
import com.airesearch.entity.Document.DocumentStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

    Optional<Document> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    List<Document> findByWorkspaceIdOrderByCreatedAtDesc(UUID workspaceId);

    List<Document> findByWorkspaceIdAndIdIn(UUID workspaceId, Collection<UUID> ids);

    List<Document> findByWorkspaceIdAndStatus(UUID workspaceId, DocumentStatus status);

    List<Document> findTop50ByStatusAndCreatedAtBefore(DocumentStatus status, Instant cutoff);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Document d WHERE d.id = :id")
    Optional<Document> lock(UUID id);

    @Query("""
            SELECT COALESCE(SUM(d.sizeBytes), 0) FROM Document d
            WHERE d.workspaceId = :workspaceId AND d.status <> com.airesearch.entity.Document.DocumentStatus.FAILED
            """)
    long storedBytes(UUID workspaceId);
}
