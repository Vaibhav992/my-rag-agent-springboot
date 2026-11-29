CREATE FUNCTION lexeme_count(words TSVECTOR) RETURNS INTEGER
    LANGUAGE sql
    IMMUTABLE
    PARALLEL SAFE
RETURN (SELECT COALESCE(sum(cardinality(entry.positions)), 0)::INTEGER FROM unnest(words) AS entry);

ALTER TABLE vector_store
    ADD COLUMN search_words TSVECTOR GENERATED ALWAYS AS (to_tsvector('english', content)) STORED,
    ADD COLUMN search_length INTEGER GENERATED ALWAYS AS (lexeme_count(to_tsvector('english', content))) STORED;

CREATE INDEX vector_store_workspace_idx ON vector_store ((metadata ->> 'workspaceId'));
