package com.airesearch.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.airesearch.config.AiSettings.AiProperties;
import com.airesearch.dto.BillingDtos.ProviderKey;
import com.airesearch.dto.DocumentDtos.EmbeddingPurpose;
import com.airesearch.dto.DocumentDtos.Embeddings;
import com.airesearch.entity.ProviderUsage.KeySource;
import com.airesearch.exception.ErrorCode;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EmbeddingServiceTest {

    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicInteger status = new AtomicInteger(200);
    private HttpServer server;
    private EmbeddingService service;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v2/embed", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = """
                    {"embeddings":{"float":[[0.1,0.2],[0.3,0.4]]},"meta":{"billed_units":{"input_tokens":7}}}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status.get(), body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        service = new EmbeddingService(new AiProperties(
                new AiProperties.DeepSeek("", baseUrl, "chat", 10),
                new AiProperties.Cohere("", baseUrl, "document-model", "query-model", 1024)));
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void sendsTheFieldsCohereExpectsAndReadsBilledTokens() {
        Embeddings result = embed(EmbeddingPurpose.DOCUMENT);

        assertThat(result.vectors()).hasSize(2);
        assertThat(result.tokens()).isEqualTo(7);
        assertThat(requestBody.get())
                .contains("\"input_type\":\"search_document\"")
                .contains("\"output_dimension\":1024")
                .contains("\"embedding_types\":[\"float\"]")
                .contains("\"model\":\"document-model\"");
    }

    @Test
    void usesTheQueryModelForQuestions() {
        embed(EmbeddingPurpose.QUERY);

        assertThat(requestBody.get()).contains("search_query", "query-model");
    }

    @Test
    void reportsAnExhaustedQuota() {
        status.set(429);

        assertThatThrownBy(() -> embed(EmbeddingPurpose.QUERY))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PROVIDER_LIMIT);
    }

    private Embeddings embed(EmbeddingPurpose purpose) {
        return service.embed(new ProviderKey("key", KeySource.PLATFORM), List.of("a", "b"), purpose);
    }
}
