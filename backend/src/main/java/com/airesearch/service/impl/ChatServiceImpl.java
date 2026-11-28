package com.airesearch.service.impl;

import com.airesearch.config.AiProperties;
import com.airesearch.dto.AnswerProgress;
import com.airesearch.dto.AnswerResponse;
import com.airesearch.dto.Assessment;
import com.airesearch.dto.ChatMessageResponse;
import com.airesearch.dto.ChatSummary;
import com.airesearch.dto.CreateChatRequest;
import com.airesearch.dto.GeneratedAnswer;
import com.airesearch.dto.MeteredOperation;
import com.airesearch.dto.Passage;
import com.airesearch.dto.ProviderKey;
import com.airesearch.dto.TokenUsage;
import com.airesearch.entity.AiInteraction;
import com.airesearch.entity.AnswerStatus;
import com.airesearch.entity.ApiProvider;
import com.airesearch.entity.Chat;
import com.airesearch.entity.ChatMessage;
import com.airesearch.entity.KeySource;
import com.airesearch.entity.MessageRole;
import com.airesearch.entity.UsageOutcome;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.mapper.ChatMapper;
import com.airesearch.repository.AiInteractionRepository;
import com.airesearch.repository.ChatMessageRepository;
import com.airesearch.repository.ChatRepository;
import com.airesearch.service.AnswerEngine;
import com.airesearch.service.ChatService;
import com.airesearch.service.DocumentService;
import com.airesearch.service.LiveEventService;
import com.airesearch.service.MeteringService;
import com.airesearch.service.ProviderKeyService;
import com.airesearch.service.RetrievalService;
import com.airesearch.service.WorkspaceService;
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
public class ChatServiceImpl implements ChatService {

    private static final String PROGRESS_EVENT = "answer-progress";
    private static final String REFUSAL = "I could not find this in your documents. Try rephrasing the question or attach more documents.";
    private static final String WITHHELD = "I could not verify an answer from your documents, so I am not showing one. Please rephrase.";

    private final ChatRepository chats;
    private final ChatMessageRepository messages;
    private final AiInteractionRepository interactions;
    private final ChatMapper chatMapper;
    private final WorkspaceService workspaces;
    private final DocumentService documents;
    private final RetrievalService retrieval;
    private final ProviderKeyService providerKeys;
    private final AnswerEngine answerEngine;
    private final ChatContextBuilder contextBuilder;
    private final AnswerAssessor assessor;
    private final ConversationGuard guard;
    private final MeteringService metering;
    private final LiveEventService liveEvents;
    private final AiProperties aiProperties;
    private final TransactionTemplate transactions;

    @Override
    @Transactional
    public ChatSummary create(UUID userId, UUID workspaceId, CreateChatRequest request) {
        workspaces.requireMember(userId, workspaceId);
        List<UUID> attached = request.documentIds() == null ? List.of() : request.documentIds();
        if (!attached.isEmpty()) {
            documents.readyDocumentIds(userId, workspaceId, attached);
        }

        return chatMapper.toSummary(
                chats.save(Chat.open(workspaceId, userId, request.title().strip(), attached)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatSummary> list(UUID userId, UUID workspaceId) {
        workspaces.requireMember(userId, workspaceId);

        return chats.findByWorkspaceIdAndUserIdOrderByCreatedAtDesc(workspaceId, userId).stream()
                .map(chatMapper::toSummary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatMessageResponse> messages(UUID userId, UUID workspaceId, UUID chatId) {
        require(userId, workspaceId, chatId);

        return messages.findByChatIdOrderByCreatedAt(chatId).stream()
                .map(chatMapper::toResponse)
                .toList();
    }

    @Override
    public AnswerResponse ask(UUID userId, UUID workspaceId, UUID chatId, String question) {
        Chat chat = require(userId, workspaceId, chatId);

        try (var permit = guard.acquire(userId)) {
            return answer(new Turn(userId, chat, question.strip(), Instant.now()));
        }
    }

    @Override
    @Transactional
    public void flag(UUID userId, UUID workspaceId, UUID chatId, UUID messageId) {
        require(userId, workspaceId, chatId);

        interactions.findByMessageIdAndUserId(messageId, userId)
                .filter(interaction -> chatId.equals(interaction.getChatId()))
                .orElseThrow(() -> new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "Answer not found"))
                .flag();
    }

    @Override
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
        return record(turn, new Reply(operation, generated, assessment, context.sources()));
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
        var citations = delivered ? assessment.citations() : List.<com.airesearch.entity.Citation>of();
        UUID chatId = turn.chat().getId();

        messages.save(ChatMessage.question(chatId, outcome, turn.question(), turn.askedAt()));
        ChatMessage saved = messages.save(ChatMessage.answer(chatId, outcome, shown, citations));

        interactions.save(AiInteraction.builder()
                .userId(turn.userId())
                .workspaceId(turn.chat().getWorkspaceId())
                .chatId(chatId)
                .messageId(saved.getId())
                .question(turn.question())
                .answer(reply.generated() == null ? null : reply.generated().text())
                .outcome(outcome)
                .reason(assessment == null ? "No passage passed the evidence gate" : assessment.reason())
                .sources(reply.sources())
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

    private record Reply(
            MeteredOperation operation,
            GeneratedAnswer generated,
            Assessment assessment,
            List<com.airesearch.entity.Citation> sources) {

        static Reply refused() {
            return new Reply(null, null, null, List.of());
        }
    }
}
