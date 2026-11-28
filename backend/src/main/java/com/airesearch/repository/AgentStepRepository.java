package com.airesearch.repository;

import com.airesearch.entity.AgentStep;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AgentStepRepository extends JpaRepository<AgentStep, UUID> {

    List<AgentStep> findByRunIdOrderByNumber(UUID runId);

    @Modifying
    @Query("DELETE FROM AgentStep s WHERE s.runId = :runId")
    void clear(UUID runId);
}
