package com.airesearch.dto.event;

import com.airesearch.entity.Notification.NotificationType;
import com.airesearch.entity.VerificationToken.TokenPurpose;
import java.util.UUID;

public final class Events {

    private Events() {}

    public record AgentRunRequested(UUID runId) implements DomainEvent {

        public static final String TYPE = "agent.run-requested";

        @Override
        public String topic() {
            return Topics.AGENT_RUNS;
        }

        @Override
        public String key() {
            return runId.toString();
        }

        @Override
        public String type() {
            return TYPE;
        }
    }

    public record DocumentDeleted(UUID documentId, String storageKey, String uploadId) implements DomainEvent {

        public static final String TYPE = "document.deleted";

        @Override
        public String topic() {
            return Topics.DOCUMENT_CLEANUP;
        }

        @Override
        public String key() {
            return documentId.toString();
        }

        @Override
        public String type() {
            return TYPE;
        }
    }

    public record EmailRequested(UUID userId, TokenPurpose purpose) implements DomainEvent {

        public static final String TYPE = "email.requested";

        @Override
        public String topic() {
            return Topics.NOTIFICATIONS;
        }

        @Override
        public String key() {
            return userId.toString();
        }

        @Override
        public String type() {
            return TYPE;
        }
    }

    public record IngestionRequested(UUID documentId, int fromPage) implements DomainEvent {

        public static final String TYPE = "document.ingestion-requested";

        @Override
        public String topic() {
            return Topics.DOCUMENT_INGESTION;
        }

        @Override
        public String key() {
            return documentId.toString();
        }

        @Override
        public String type() {
            return TYPE;
        }
    }

    public record NotificationRequested(
            UUID userId, NotificationType kind, String title, String message, UUID resourceId) implements DomainEvent {

        public static final String TYPE = "notification.requested";

        @Override
        public String topic() {
            return Topics.NOTIFICATIONS;
        }

        @Override
        public String key() {
            return userId.toString();
        }

        @Override
        public String type() {
            return TYPE;
        }
    }

    public record WorkspaceDeleting(UUID workspaceId) {}
}
