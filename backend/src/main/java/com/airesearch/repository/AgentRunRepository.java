package com.airesearch.repository;

import com.airesearch.entity.AgentRun;
import com.airesearch.entity.AgentRun.AgentRunStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AgentRunRepository extends JpaRepository<AgentRun, UUID> {

    List<AgentRun> findByWorkspaceIdAndUserIdOrderByCreatedAtDesc(UUID workspaceId, UUID userId);

    Optional<AgentRun> findByIdAndWorkspaceIdAndUserId(UUID id, UUID workspaceId, UUID userId);

    boolean existsByIdAndStatus(UUID id, AgentRunStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM AgentRun r WHERE r.id = :id")
    Optional<AgentRun> lock(UUID id);
}
