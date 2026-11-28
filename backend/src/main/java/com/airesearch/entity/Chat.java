package com.airesearch.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "chat")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Chat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID workspaceId;

    private UUID userId;

    private String title;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "chat_document", joinColumns = @JoinColumn(name = "chat_id"))
    @Column(name = "document_id")
    private Set<UUID> documentIds = new HashSet<>();

    private Instant createdAt;

    public static Chat open(UUID workspaceId, UUID userId, String title, List<UUID> documentIds) {
        Chat chat = new Chat();
        chat.workspaceId = workspaceId;
        chat.userId = userId;
        chat.title = title;
        chat.documentIds.addAll(documentIds);
        chat.createdAt = Instant.now();
        return chat;
    }
}
