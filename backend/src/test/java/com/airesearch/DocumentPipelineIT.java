package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.airesearch.dto.BillingDtos.SaveApiKeyRequest;
import com.airesearch.dto.DocumentDtos.InitiateUploadRequest;
import com.airesearch.dto.DocumentDtos.InitiateUploadResponse;
import com.airesearch.dto.DocumentDtos.SearchRequestBody;
import com.airesearch.dto.DocumentDtos.UploadedPart;
import com.airesearch.dto.NotificationDtos.UnreadCountResponse;
import com.airesearch.entity.Document.DocumentStatus;
import com.airesearch.service.CreditService;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;

class DocumentPipelineIT extends DocumentTest {

    @Autowired
    private CreditService credits;

    @LocalServerPort
    private int port;

    @Test
    void uploadsInPartsResumesAndIndexesWithPageNumbers() throws Exception {
        Session user = newUser();
        UUID workspaceId = workspaceOf(user);
        byte[] file = pdf(REACTOR_PAGES, 6 * 1024 * 1024);
        InitiateUploadResponse upload = initiate(user, workspaceId, file.length);
        assertThat(upload.partCount()).isEqualTo(2);

        uploadPart(user, workspaceId, upload, file, 1);
        send(user, DOCUMENTS + "/{id}/complete", null, workspaceId, upload.documentId())
                .expectStatus()
                .isEqualTo(422);
        List<UploadedPart> stored = client.get()
                .uri(DOCUMENTS + "/{id}/parts", workspaceId, upload.documentId())
                .headers(headers -> headers.setBearerAuth(user.accessToken()))
                .exchange()
                .expectBody(new ParameterizedTypeReference<List<UploadedPart>>() {})
                .returnResult()
                .getResponseBody();
        assertThat(stored).extracting(UploadedPart::partNumber).containsExactly(1);

        uploadPart(user, workspaceId, upload, file, 2);
        send(user, DOCUMENTS + "/{id}/complete", null, workspaceId, upload.documentId())
                .expectStatus()
                .isOk();

        var ready = awaitStatus(user, workspaceId, upload.documentId(), DocumentStatus.READY);
        assertThat(ready.pageCount()).isEqualTo(3);
        assertThat(ready.progressPercent()).isEqualTo(100);
        assertThat(vectorCount(upload.documentId())).isEqualTo(3);
        assertThat(credits.balance(user.userId()).available()).isLessThan(100);
        assertThat(credits.balance(user.userId()).reserved()).isZero();
        await().atMost(Duration.ofSeconds(30))
                .until(() -> !mailsTo(user.email(), "Your document is ready").isEmpty());

        send(user, "/api/v1/workspaces/{id}/search", new SearchRequestBody("liquid sodium reactor", null), workspaceId)
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$[0].page")
                .isEqualTo(1);
    }

    @Test
    void findsAPageByItsWordsWhenMeaningScoresAreLow() throws Exception {
        Session user = newUser();
        UUID workspaceId = workspaceOf(user);
        UUID documentId = upload(user, workspaceId, pdf(REACTOR_PAGES, 0));
        awaitStatus(user, workspaceId, documentId, DocumentStatus.READY);

        send(user, "/api/v1/workspaces/{id}/search", new SearchRequestBody("inspecting turbines", null), workspaceId)
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$[0].page")
                .isEqualTo(3);
        send(user, "/api/v1/workspaces/{id}/search", new SearchRequestBody("croissant bakeries", null), workspaceId)
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.length()")
                .isEqualTo(0);
    }

    @Test
    void pushesProgressAndNotificationsToAConnectedBrowser() throws Exception {
        Session user = newUser();
        UUID workspaceId = workspaceOf(user);
        var received = new CopyOnWriteArrayList<String>();

        try (var http = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(
                    URI.create("http://localhost:" + port + "/api/v1/notifications/stream"))
                    .header("Authorization", "Bearer " + user.accessToken())
                    .build();
            var response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
            assertThat(response.statusCode()).isEqualTo(200);
            Thread reader = Thread.ofVirtual().start(() -> collectLines(response.body(), received));

            upload(user, workspaceId, pdf(REACTOR_PAGES, 0));

            await().atMost(Duration.ofSeconds(60)).until(() -> received.contains("event:notification"));
            assertThat(received).contains("event:document-progress");
            assertThat(received).anyMatch(line -> line.contains("You can chat with it now"));
            assertThat(mailsTo(user.email(), "Your document is ready")).isEmpty();
            response.body().close();
            reader.interrupt();
        }
    }

    @Test
    void keepsNotificationsUnreadUntilTheOwnerReadsThem() throws Exception {
        Session user = newUser();
        UUID workspaceId = workspaceOf(user);
        upload(user, workspaceId, pdf(REACTOR_PAGES, 0));
        await().atMost(Duration.ofSeconds(60)).until(() -> unread(user) == 1);
        UUID notificationId = jdbcClient.sql("SELECT id FROM notification WHERE user_id = :id")
                .param("id", user.userId())
                .query(UUID.class)
                .single();

        send(newUser(), "/api/v1/notifications/{id}/read", null, notificationId).expectStatus().isNotFound();
        assertThat(unread(user)).isEqualTo(1);
        send(user, "/api/v1/notifications/{id}/read", null, notificationId).expectStatus().isNoContent();

        assertThat(unread(user)).isZero();
    }

    private long unread(Session user) {
        return get(user, "/api/v1/notifications/unread-count", UnreadCountResponse.class).unread();
    }

    private void collectLines(InputStream stream, List<String> received) {
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            reader.lines().forEach(received::add);
        } catch (IOException | UncheckedIOException closed) {
            received.add("closed");
        }
    }

    @Test
    void rejectsFilesThatAreNotPdfsOrTooLarge() throws Exception {
        Session user = newUser();
        UUID workspaceId = workspaceOf(user);
        byte[] fake = "this is not a pdf".getBytes(StandardCharsets.UTF_8);
        InitiateUploadResponse upload = initiate(user, workspaceId, fake.length);
        uploadPart(user, workspaceId, upload, fake, 1);

        send(user, DOCUMENTS + "/{id}/complete", null, workspaceId, upload.documentId())
                .expectStatus()
                .isEqualTo(422);
        send(user, DOCUMENTS, new InitiateUploadRequest("big.pdf", 30L * 1024 * 1024), workspaceId)
                .expectStatus()
                .isEqualTo(422);
        send(user, DOCUMENTS, new InitiateUploadRequest("../escape.pdf", 10), workspaceId)
                .expectStatus()
                .isBadRequest();
    }

    @Test
    void hidesDocumentsFromOtherUsers() throws Exception {
        Session owner = newUser();
        Session stranger = newUser();
        UUID workspaceId = workspaceOf(owner);
        UUID documentId = upload(owner, workspaceId, pdf(REACTOR_PAGES, 0));
        awaitStatus(owner, workspaceId, documentId, DocumentStatus.READY);

        for (UUID target : List.of(workspaceId, workspaceOf(stranger))) {
            client.get()
                    .uri(DOCUMENTS + "/{id}/download-url", target, documentId)
                    .headers(headers -> headers.setBearerAuth(stranger.accessToken()))
                    .exchange()
                    .expectStatus()
                    .isNotFound();
        }
        send(
                stranger,
                "/api/v1/workspaces/{id}/search",
                new SearchRequestBody("liquid sodium reactor", List.of(documentId)),
                workspaceOf(stranger))
                .expectStatus()
                .isNotFound();
    }

    @Test
    void removesTheFileAndVectorsWithTheDocument() throws Exception {
        Session user = newUser();
        UUID workspaceId = workspaceOf(user);
        UUID documentId = upload(user, workspaceId, pdf(REACTOR_PAGES, 0));
        awaitStatus(user, workspaceId, documentId, DocumentStatus.READY);

        client.delete()
                .uri(DOCUMENTS + "/{id}", workspaceId, documentId)
                .headers(headers -> headers.setBearerAuth(user.accessToken()))
                .exchange()
                .expectStatus()
                .isNoContent();

        await().atMost(Duration.ofSeconds(30)).until(() -> vectorCount(documentId) == 0);
        await().atMost(Duration.ofSeconds(30)).until(() -> s3.listObjectsV2(request -> request
                .bucket("test-bucket")
                .prefix("test-root/workspaces/" + workspaceId))
                .contents()
                .isEmpty());
    }

    @Test
    void pausesWithoutCreditsAndResumesAfterAGrant() throws Exception {
        Session user = newUser();
        UUID workspaceId = workspaceOf(user);
        credits.reserve(user.userId(), "drain", 100);

        UUID documentId = upload(user, workspaceId, pdf(REACTOR_PAGES, 0));
        awaitStatus(user, workspaceId, documentId, DocumentStatus.PAUSED_CREDITS);
        credits.release(user.userId(), "drain");
        send(user, DOCUMENTS + "/{id}/resume", null, workspaceId, documentId).expectStatus().isOk();

        awaitStatus(user, workspaceId, documentId, DocumentStatus.READY);
    }

    @Test
    void chargesNothingWhenTheUserBringsACohereKey() throws Exception {
        Session user = newUser();
        UUID workspaceId = workspaceOf(user);
        client.put()
                .uri("/api/v1/api-keys/COHERE")
                .headers(headers -> headers.setBearerAuth(user.accessToken()))
                .body(new SaveApiKeyRequest("own-cohere-key-1234567890"))
                .exchange()
                .expectStatus()
                .isOk();

        UUID documentId = upload(user, workspaceId, pdf(REACTOR_PAGES, 0));
        awaitStatus(user, workspaceId, documentId, DocumentStatus.READY);

        assertThat(credits.balance(user.userId()).available()).isEqualTo(100);
    }

    @Test
    void failsClearlyWhenAPdfHasNoText() throws Exception {
        Session user = newUser();
        UUID workspaceId = workspaceOf(user);

        UUID documentId = upload(user, workspaceId, pdf(List.of(" ", " "), 0));

        var failed = awaitStatus(user, workspaceId, documentId, DocumentStatus.FAILED);
        assertThat(failed.failureReason()).contains("No text");
    }
}
