package com.airesearch.service;

import com.airesearch.config.AiSettings.AiProperties;
import com.airesearch.dto.BillingDtos.MeteredOperation;
import com.airesearch.dto.BillingDtos.ProviderKey;
import com.airesearch.dto.BillingDtos.TokenUsage;
import com.airesearch.dto.ChatDtos.AnswerProgress;
import com.airesearch.dto.ChatDtos.AnswerResponse;
import com.airesearch.dto.ChatDtos.Assessment;
import com.airesearch.dto.ChatDtos.ChatMessageResponse;
import com.airesearch.dto.ChatDtos.ChatSummary;
import com.airesearch.dto.ChatDtos.CreateChatRequest;
import com.airesearch.dto.ChatDtos.GeneratedAnswer;
import com.airesearch.dto.DocumentDtos.Passage;
import com.airesearch.entity.AiInteraction;
import com.airesearch.entity.ApiKeySecret.ApiProvider;
import com.airesearch.entity.Chat;
import com.airesearch.entity.ChatMessage;
import com.airesearch.entity.ChatMessage.AnswerStatus;
import com.airesearch.entity.ChatMessage.MessageRole;
import com.airesearch.entity.ProviderUsage.KeySource;
import com.airesearch.entity.ProviderUsage.UsageOutcome;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.repository.AiInteractionRepository;
import com.airesearch.repository.ChatMessageRepository;
import com.airesearch.repository.ChatRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class ChatService {

    private static final String PROGRESS_EVENT = "answer-progress";
    private static final String REFUSAL = "I could not find this in your documents. Try rephrasing the question or attach more documents.";
    private static final String WITHHELD = "I could not verify an answer from your documents, so I am not showing one. Please rephrase.";

    private final ChatRepository chats;
    private final ChatMessageRepository messages;
    private final AiInteractionRepository interactions;
    private final WorkspaceService workspaces;
    private final DocumentService documents;
    private final RetrievalService retrieval;
    private final ApiKeyService providerKeys;
    private final AnswerEngine answerEngine;
    private final ChatContextBuilder contextBuilder;
    private final AnswerAssessor assessor;
    private final ConversationGuard guard;
    private final MeteringService metering;
    private final LiveEventService liveEvents;
    private final AiProperties aiProperties;
    private final TransactionTemplate transactions;

    @Transactional
    public ChatSummary create(UUID userId, UUID workspaceId, CreateChatRequest request) {
        workspaces.requireMember(userId, workspaceId);
        List<UUID> attached = request.documentIds() == null ? List.of() : request.documentIds();
        if (!attached.isEmpty()) {
            documents.readyDocumentIds(userId, workspaceId, attached);
        }

        return ChatSummary.from(
                chats.save(Chat.open(workspaceId, userId, request.title().strip(), attached)));
    }

    @Transactional(readOnly = true)
    public List<ChatSummary> list(UUID userId, UUID workspaceId) {
        workspaces.requireMember(userId, workspaceId);

        return chats.findByWorkspaceIdAndUserIdOrderByCreatedAtDesc(workspaceId, userId).stream()
                .map(ChatSummary::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> messages(UUID userId, UUID workspaceId, UUID chatId) {
        require(userId, workspaceId, chatId);

        return messages.findByChatIdOrderByCreatedAt(chatId).stream()
                .map(ChatMessageResponse::from)
                .toList();
    }

    public AnswerResponse ask(UUID userId, UUID workspaceId, UUID chatId, String question) {
        Chat chat = require(userId, workspaceId, chatId);

        try (var permit = guard.acquire(userId)) {
            return answer(new Turn(userId, chat, question.strip(), Instant.now()));
        }
    }

    @Transactional
    public void flag(UUID userId, UUID workspaceId, UUID chatId, UUID messageId) {
        require(userId, workspaceId, chatId);

        interactions.findByMessageIdAndUserId(messageId, userId)
                .filter(interaction -> chatId.equals(interaction.getChatId()))
                .orElseThrow(() -> new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "Answer not found"))
                .flag();
    }

    @Transactional
    public void delete(UUID userId, UUID workspaceId, UUID chatId) {
        chats.delete(require(userId, workspaceId, chatId));
    }

    private AnswerResponse answer(Turn turn) {
        List<ChatMessage> history = messages.findTop20ByChatIdAndStatusOrderByCreatedAtDesc(
                turn.chat().getId(), AnswerStatus.DELIVERED);

        publish(turn, "searching");
        List<Passage> passages = search(turn, history);
        if (passages.isEmpty()) {
            return record(turn, Reply.refused());
        }

        ProviderKey key = providerKeys.resolve(turn.userId(), ApiProvider.DEEPSEEK);
        if (key.source() == KeySource.PLATFORM) {
            guard.requireNotCoolingDown(turn.userId());
        }
        var context = contextBuilder.build(turn.question(), passages, history);
        var operation = new MeteredOperation(
                turn.userId(),
                "chat:" + UUID.randomUUID(),
                aiProperties.deepseek().model(),
                key.source(),
                new TokenUsage(context.estimatedTokens(), aiProperties.deepseek().maxOutputTokens()));
        metering.begin(operation);

        GeneratedAnswer generated;
        Assessment assessment;
        try {
            publish(turn, "writing");
            generated = answerEngine.generate(key, context.messages());
            publish(turn, "verifying");
            assessment = assessor.assess(
                    turn.userId(), operation.model(), turn.question(), context.sources(), generated.text());
        } catch (RuntimeException exception) {
            metering.complete(operation, TokenUsage.NONE, UsageOutcome.FAILED);
            throw exception;
        }

        if (!assessment.isDelivered()) {
            guard.recordWithheld(turn.userId());
        }
        return record(turn, new Reply(operation, generated, assessment));
    }

    private List<Passage> search(Turn turn, List<ChatMessage> history) {
        Chat chat = turn.chat();
        String query = history.stream()
                .filter(message -> message.getRole() == MessageRole.USER)
                .findFirst()
                .map(previous -> previous.getContent() + "\n" + turn.question())
                .orElse(turn.question());

        return retrieval.search(
                turn.userId(), chat.getWorkspaceId(), new ArrayList<>(chat.getDocumentIds()), query);
    }

    private AnswerResponse record(Turn turn, Reply reply) {
        AnswerResponse response = transactions.execute(status -> store(turn, reply));
        publish(turn, "done");
        return response;
    }

    private AnswerResponse store(Turn turn, Reply reply) {
        Assessment assessment = reply.assessment();
        AnswerStatus outcome = assessment == null ? AnswerStatus.REFUSED : assessment.status();
        boolean delivered = outcome == AnswerStatus.DELIVERED;
        TokenUsage usage = reply.generated() == null ? TokenUsage.NONE : reply.generated().usage();
        long credits = reply.operation() == null
                ? 0
                : metering.complete(
                        reply.operation(), usage, delivered ? UsageOutcome.DELIVERED : UsageOutcome.WITHHELD);

        String shown = delivered ? reply.generated().text() : (assessment == null ? REFUSAL : WITHHELD);
        var citations = delivered ? assessment.citations() : List.<com.airesearch.entity.ChatMessage.Citation>of();
        UUID chatId = turn.chat().getId();

        messages.save(ChatMessage.question(chatId, outcome, turn.question(), turn.askedAt()));
        ChatMessage saved = messages.save(ChatMessage.answer(
                chatId, outcome, shown, citations, assessment == null ? null : assessment.confidence()));

        interactions.save(AiInteraction.builder()
                .userId(turn.userId())
                .workspaceId(turn.chat().getWorkspaceId())
                .chatId(chatId)
                .messageId(saved.getId())
                .outcome(outcome)
                .reason(assessment == null ? "No passage passed the evidence gate" : assessment.reason())
                .model(reply.operation() == null ? null : reply.operation().model())
                .keySource(reply.operation() == null ? null : reply.operation().keySource())
                .inputTokens(usage.inputTokens())
                .outputTokens(usage.outputTokens())
                .credits(credits)
                .confidence(assessment == null ? null : assessment.confidence())
                .verifier(assessment == null ? null : assessment.verifier())
                .latencyMillis(Instant.now().toEpochMilli() - turn.askedAt().toEpochMilli())
                .build());

        return new AnswerResponse(
                saved.getId(),
                outcome,
                shown,
                citations,
                assessment == null ? null : assessment.confidence(),
                credits);
    }

    private Chat require(UUID userId, UUID workspaceId, UUID chatId) {
        workspaces.requireMember(userId, workspaceId);

        return chats.findByIdAndWorkspaceIdAndUserId(chatId, workspaceId, userId)
                .orElseThrow(() -> new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "Chat not found"));
    }

    private void publish(Turn turn, String stage) {
        liveEvents.publish(turn.userId(), PROGRESS_EVENT, new AnswerProgress(turn.chat().getId(), stage));
    }

    private record Turn(UUID userId, Chat chat, String question, Instant askedAt) {}

    private record Reply(MeteredOperation operation, GeneratedAnswer generated, Assessment assessment) {

        static Reply refused() {
            return new Reply(null, null, null);
        }
    }
}
