package com.airesearch.repository;

import com.airesearch.entity.Chat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatRepository extends JpaRepository<Chat, UUID> {

    List<Chat> findByWorkspaceIdAndUserIdOrderByCreatedAtDesc(UUID workspaceId, UUID userId);

    Optional<Chat> findByIdAndWorkspaceIdAndUserId(UUID id, UUID workspaceId, UUID userId);
}
