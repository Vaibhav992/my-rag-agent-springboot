package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.airesearch.dto.DocumentDtos.DocumentResponse;
import com.airesearch.dto.DocumentDtos.InitiateUploadRequest;
import com.airesearch.dto.DocumentDtos.InitiateUploadResponse;
import com.airesearch.dto.DocumentDtos.PartUrl;
import com.airesearch.dto.DocumentDtos.PartUrlsRequest;
import com.airesearch.dto.WorkspaceDtos.WorkspaceResponse;
import com.airesearch.entity.Document.DocumentStatus;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.cos.COSStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.core.ParameterizedTypeReference;

public abstract class DocumentTest extends IntegrationTest {

    protected static final String DOCUMENTS = "/api/v1/workspaces/{workspaceId}/documents";
    protected static final List<String> REACTOR_PAGES = List.of(
            "The reactor is cooled by liquid sodium.",
            "Control rods contain boron carbide.",
            "The turbine hall is inspected every spring.");

    protected static byte[] pdf(List<String> pages, int paddingBytes) throws IOException {
        try (var document = new PDDocument(); var output = new ByteArrayOutputStream()) {
            var font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (String text : pages) {
                var page = new PDPage();
                document.addPage(page);
                try (var content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(font, 12);
                    content.newLineAtOffset(50, 700);
                    content.showText(text);
                    content.endText();
                }
            }
            if (paddingBytes > 0) {
                byte[] noise = new byte[paddingBytes];
                new Random(7).nextBytes(noise);
                COSStream padding = document.getDocument().createCOSStream();
                try (var stream = padding.createRawOutputStream()) {
                    stream.write(noise);
                }
                document.getDocumentCatalog().getCOSObject().setItem(COSName.getPDFName("Padding"), padding);
            }
            document.save(output);
            return output.toByteArray();
        }
    }

    protected UUID workspaceOf(Session user) {
        return client.get()
                .uri("/api/v1/workspaces")
                .headers(headers -> headers.setBearerAuth(user.accessToken()))
                .exchange()
                .expectBody(new ParameterizedTypeReference<List<WorkspaceResponse>>() {})
                .returnResult()
                .getResponseBody()
                .getFirst()
                .id();
    }

    protected InitiateUploadResponse initiate(Session user, UUID workspaceId, long size) {
        return send(user, DOCUMENTS, new InitiateUploadRequest("reactor.pdf", size), workspaceId)
                .expectStatus()
                .isCreated()
                .expectBody(InitiateUploadResponse.class)
                .returnResult()
                .getResponseBody();
    }

    protected void uploadPart(Session user, UUID workspaceId, InitiateUploadResponse upload, byte[] file, int part)
            throws Exception {
        List<PartUrl> urls = send(
                user,
                DOCUMENTS + "/{documentId}/part-urls",
                new PartUrlsRequest(List.of(part)),
                workspaceId,
                upload.documentId())
                .expectStatus()
                .isOk()
                .expectBody(new ParameterizedTypeReference<List<PartUrl>>() {})
                .returnResult()
                .getResponseBody();
        int from = Math.toIntExact((part - 1) * upload.partSize());
        int to = Math.toIntExact(Math.min(file.length, from + upload.partSize()));

        try (var http = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(urls.getFirst().url())
                    .PUT(HttpRequest.BodyPublishers.ofByteArray(Arrays.copyOfRange(file, from, to)))
                    .build();
            assertThat(http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(200);
        }
    }

    protected UUID upload(Session user, UUID workspaceId, byte[] file) throws Exception {
        InitiateUploadResponse upload = initiate(user, workspaceId, file.length);
        for (int part = 1; part <= upload.partCount(); part++) {
            uploadPart(user, workspaceId, upload, file, part);
        }
        send(user, DOCUMENTS + "/{documentId}/complete", null, workspaceId, upload.documentId())
                .expectStatus()
                .isOk();
        return upload.documentId();
    }

    protected DocumentResponse awaitStatus(Session user, UUID workspaceId, UUID documentId, DocumentStatus status) {
        await().atMost(Duration.ofSeconds(60))
                .until(() -> document(user, workspaceId, documentId).status() == status);
        return document(user, workspaceId, documentId);
    }

    protected DocumentResponse document(Session user, UUID workspaceId, UUID documentId) {
        return get(user, DOCUMENTS + "/{documentId}", DocumentResponse.class, workspaceId, documentId);
    }

    protected long vectorCount(UUID documentId) {
        return jdbcClient.sql("SELECT count(*) FROM vector_store WHERE metadata ->> 'documentId' = :id")
                .param("id", documentId.toString())
                .query(Long.class)
                .single();
    }
}
