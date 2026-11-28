package com.airesearch.service.impl;

import com.airesearch.config.AiProperties;
import com.airesearch.dto.EmbeddingPurpose;
import com.airesearch.dto.Embeddings;
import com.airesearch.dto.ProviderKey;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.service.EmbeddingService;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Service
public class CohereEmbeddingServiceImpl implements EmbeddingService {

    private static final int MAX_TEXTS_PER_CALL = 96;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(60);

    private final AiProperties.Cohere properties;
    private final RestClient restClient;

    public CohereEmbeddingServiceImpl(AiProperties properties) {
        this.properties = properties.cohere();
        var requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
        requestFactory.setReadTimeout(READ_TIMEOUT);
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(this.properties.baseUrl())
                .build();
    }

    @Override
    public String model(EmbeddingPurpose purpose) {
        return purpose == EmbeddingPurpose.DOCUMENT ? properties.documentModel() : properties.queryModel();
    }

    @Override
    public Embeddings embed(ProviderKey key, List<String> texts, EmbeddingPurpose purpose) {
        List<float[]> vectors = new ArrayList<>(texts.size());
        long tokens = 0;

        for (int start = 0; start < texts.size(); start += MAX_TEXTS_PER_CALL) {
            List<String> batch = texts.subList(start, Math.min(start + MAX_TEXTS_PER_CALL, texts.size()));
            EmbedResponse response = call(key, batch, purpose);

            vectors.addAll(response.embeddings().vectors());
            tokens += response.billedTokens();
        }
        if (vectors.size() != texts.size()) {
            throw new ApplicationException(ErrorCode.PROVIDER_ERROR, "The embedding provider returned too few vectors");
        }
        return new Embeddings(model(purpose), vectors, tokens);
    }

    private EmbedResponse call(ProviderKey key, List<String> texts, EmbeddingPurpose purpose) {
        String inputType = purpose == EmbeddingPurpose.DOCUMENT ? "search_document" : "search_query";
        var request = new EmbedRequest(
                model(purpose), inputType, texts, List.of("float"), properties.dimensions());

        try {
            return restClient.post()
                    .uri("/v2/embed")
                    .headers(headers -> headers.setBearerAuth(key.apiKey()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(EmbedResponse.class);
        } catch (RestClientResponseException exception) {
            throw ProviderErrors.translate("Cohere", HttpStatus.resolve(exception.getStatusCode().value()), exception);
        } catch (RestClientException exception) {
            throw ProviderErrors.translate("Cohere", null, exception);
        }
    }

    private record EmbedRequest(
            String model,
            @JsonProperty("input_type") String inputType,
            List<String> texts,
            @JsonProperty("embedding_types") List<String> embeddingTypes,
            @JsonProperty("output_dimension") int outputDimension) {}

    private record EmbedResponse(VectorsByType embeddings, Meta meta) {

        long billedTokens() {
            return meta == null || meta.billedUnits() == null ? 0 : meta.billedUnits().inputTokens();
        }
    }

    private record VectorsByType(@JsonProperty("float") List<float[]> vectors) {}

    private record Meta(@JsonProperty("billed_units") BilledUnits billedUnits) {}

    private record BilledUnits(@JsonProperty("input_tokens") long inputTokens) {}
}
