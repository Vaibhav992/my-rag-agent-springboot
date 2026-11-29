package com.airesearch.config;

import com.airesearch.config.AiSettings.AiProperties;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration(proxyBeanMethods = false)
public class VectorStoreConfig {

    @Bean
    VectorStore vectorStore(JdbcTemplate jdbcTemplate, AiProperties properties) {
        int dimensions = properties.cohere().dimensions();

        return PgVectorStore.builder(jdbcTemplate, new PrecomputedEmbeddings(dimensions))
                .dimensions(dimensions)
                .distanceType(PgVectorStore.PgDistanceType.COSINE_DISTANCE)
                .initializeSchema(false)
                .build();
    }

    private record PrecomputedEmbeddings(int size) implements EmbeddingModel {

        @Override
        public int dimensions() {
            return size;
        }

        @Override
        public EmbeddingResponse call(EmbeddingRequest request) {
            throw new UnsupportedOperationException("Embeddings are computed before reaching the vector store");
        }

        @Override
        public float[] embed(Document document) {
            throw new UnsupportedOperationException("Embeddings are computed before reaching the vector store");
        }
    }
}
