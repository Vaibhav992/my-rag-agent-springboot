package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.airesearch.dto.AdminStats;
import com.airesearch.dto.AgentDtos.AgentRunResponse;
import com.airesearch.dto.AgentDtos.StartAgentRunRequest;
import com.airesearch.dto.ChatDtos.AnswerResponse;
import com.airesearch.dto.ChatDtos.AskRequest;
import com.airesearch.dto.ChatDtos.ChatSummary;
import com.airesearch.dto.ChatDtos.CreateChatRequest;
import com.airesearch.entity.AgentRun.AgentRunStatus;
import com.airesearch.entity.ChatMessage.AnswerStatus;
import com.airesearch.entity.Document.DocumentStatus;
import com.airesearch.service.CreditService;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ChatAndAgentIT extends DocumentTest {

    private static final String CHATS = "/api/v1/workspaces/{workspaceId}/chats";
    private static final String RUNS = "/api/v1/workspaces/{workspaceId}/agent-runs";

    @Autowired
    private CreditService credits;

    @Test
    void answersFromTheDocumentsWithPageCitationsAndCharges() throws Exception {
        Library library = library();
        long before = credits.balance(library.user().userId()).available();

        AnswerResponse answer = ask(library, "What cooled the reactor, liquid sodium?");

        assertThat(answer.status()).isEqualTo(AnswerStatus.DELIVERED);
        assertThat(answer.answer()).contains("[1]");
        assertThat(answer.citations()).singleElement().satisfies(citation -> {
            assertThat(citation.page()).isEqualTo(1);
            assertThat(citation.documentId()).isEqualTo(library.documentId());
        });
        assertThat(answer.confidence()).isGreaterThanOrEqualTo(new java.math.BigDecimal("0.8"));
        assertThat(answer.creditsCharged()).isPositive();
        assertThat(jdbcClient.sql("SELECT confidence FROM chat_message WHERE id = :id")
                .param("id", answer.messageId())
                .query(java.math.BigDecimal.class)
                .single()).isEqualByComparingTo(answer.confidence());
        assertThat(credits.balance(library.user().userId()).available()).isEqualTo(before - answer.creditsCharged());
    }

    @Test
    void refusesWithoutCallingTheModelWhenThereIsNoEvidence() throws Exception {
        Library library = library();
        long before = credits.balance(library.user().userId()).available();

        AnswerResponse answer = ask(library, "Which bakery sells croissants?");

        assertThat(answer.status()).isEqualTo(AnswerStatus.REFUSED);
        assertThat(ai.answerCalls).hasValue(0);
        assertThat(credits.balance(library.user().userId()).available()).isEqualTo(before);
    }

    @Test
    void withholdsUncitedAndLowConfidenceAnswersWithoutCharging() throws Exception {
        Library library = library();
        long before = credits.balance(library.user().userId()).available();

        for (String marker : List.of("NOCITE", "LOWCONF")) {
            AnswerResponse answer = ask(library, "Is the reactor cooled by liquid sodium? " + marker);

            assertThat(answer.status()).isEqualTo(AnswerStatus.WITHHELD);
            assertThat(answer.answer()).doesNotContain("blue", "SHAKY");
            assertThat(answer.citations()).isEmpty();
        }
        assertThat(credits.balance(library.user().userId()).available()).isEqualTo(before);
    }

    @Test
    void showsAdministratorsNumbersButNoAnswers() throws Exception {
        Library library = library();
        ask(library, "What cooled the reactor, liquid sodium?");
        ask(library, "Is the reactor cooled by liquid sodium? LOWCONF");
        Session admin = administrator();

        String stats = get(admin, "/api/v1/admin/stats", String.class);

        assertThat(stats)
                .contains("\"delivered\"", "\"withheld\"", "\"platformCostUsd\"", "\"daily\"")
                .doesNotContain("sodium", "reactor");
        AdminStats parsed = get(admin, "/api/v1/admin/stats", AdminStats.class);
        assertThat(parsed.answers().delivered()).isPositive();
        assertThat(parsed.answers().withheld()).isPositive();
        assertThat(parsed.users().total()).isPositive();
        client.get()
                .uri("/api/v1/admin/stats")
                .headers(headers -> headers.setBearerAuth(library.user().accessToken()))
                .exchange()
                .expectStatus()
                .isForbidden();
    }

    @Test
    void keepsChatsPrivate() throws Exception {
        Library library = library();
        Session stranger = newUser();

        send(
                stranger,
                CHATS + "/{chatId}/messages",
                new AskRequest("What cooled the reactor?"),
                library.workspaceId(),
                library.chatId())
                .expectStatus()
                .isNotFound();
    }

    @Test
    void runsAnAgentThatSearchesAndReportsWithCitations() throws Exception {
        Library library = library();

        AgentRunResponse run = finish(library, start(library, "Summarise how the reactor is cooled"));

        assertThat(run.status()).isEqualTo(AgentRunStatus.COMPLETED);
        assertThat(run.result()).contains("[1]");
        assertThat(run.citations()).isNotEmpty();
        assertThat(run.credits()).isPositive();
        assertThat(jdbcClient.sql("SELECT tool FROM agent_step WHERE run_id = :id")
                .param("id", run.id())
                .query(String.class)
                .list()).containsExactly("search_passages");
    }

    @Test
    void stopsAnAgentThatKeepsCallingTools() throws Exception {
        Library library = library();
        long before = credits.balance(library.user().userId()).available();

        AgentRunResponse run = finish(library, start(library, "LOOPFOREVER about the reactor"));

        assertThat(run.status()).isEqualTo(AgentRunStatus.FAILED);
        assertThat(run.failureReason()).contains("limit");
        assertThat(credits.balance(library.user().userId()).available()).isEqualTo(before);
    }

    private Library library() throws Exception {
        Session user = newUser();
        UUID workspaceId = workspaceOf(user);
        UUID documentId = upload(user, workspaceId, pdf(REACTOR_PAGES, 0));
        awaitStatus(user, workspaceId, documentId, DocumentStatus.READY);
        ChatSummary chat = send(user, CHATS, new CreateChatRequest("Reactor", List.of(documentId)), workspaceId)
                .expectStatus()
                .isCreated()
                .expectBody(ChatSummary.class)
                .returnResult()
                .getResponseBody();
        return new Library(user, workspaceId, documentId, chat.id());
    }

    private AnswerResponse ask(Library library, String question) {
        return send(
                library.user(),
                CHATS + "/{chatId}/messages",
                new AskRequest(question),
                library.workspaceId(),
                library.chatId())
                .expectStatus()
                .isOk()
                .expectBody(AnswerResponse.class)
                .returnResult()
                .getResponseBody();
    }

    private UUID start(Library library, String goal) {
        return send(library.user(), RUNS, new StartAgentRunRequest(goal, null), library.workspaceId())
                .expectStatus()
                .isAccepted()
                .expectBody(AgentRunResponse.class)
                .returnResult()
                .getResponseBody()
                .id();
    }

    private AgentRunResponse finish(Library library, UUID runId) {
        String path = RUNS + "/{runId}";
        await().atMost(Duration.ofSeconds(60))
                .until(() -> get(library.user(), path, AgentRunResponse.class, library.workspaceId(), runId)
                        .status()
                        .isFinished());
        return get(library.user(), path, AgentRunResponse.class, library.workspaceId(), runId);
    }

    private record Library(Session user, UUID workspaceId, UUID documentId, UUID chatId) {}
}
