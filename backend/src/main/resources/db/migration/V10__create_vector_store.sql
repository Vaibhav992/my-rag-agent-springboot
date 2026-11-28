CREATE TABLE vector_store (
    id        UUID PRIMARY KEY,
    content   TEXT         NOT NULL,
    metadata  JSON         NOT NULL,
    embedding VECTOR(1024) NOT NULL
);

CREATE INDEX vector_store_embedding_idx ON vector_store USING hnsw (embedding vector_cosine_ops);
CREATE INDEX vector_store_document_idx ON vector_store ((metadata ->> 'documentId'));

DO
$$
    BEGIN
        EXECUTE format('ALTER DATABASE %I SET hnsw.iterative_scan = ''relaxed_order''', current_database());
    END
$$;
