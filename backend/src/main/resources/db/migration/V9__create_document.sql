CREATE TABLE document (
    id             UUID PRIMARY KEY,
    workspace_id   UUID         NOT NULL REFERENCES workspace (id) ON DELETE CASCADE,
    uploaded_by    UUID         NOT NULL REFERENCES app_user (id),
    file_name      VARCHAR(255) NOT NULL,
    size_bytes     BIGINT       NOT NULL CHECK (size_bytes > 0),
    status         VARCHAR(20)  NOT NULL,
    storage_key    VARCHAR(300) NOT NULL UNIQUE,
    upload_id      VARCHAR(1000),
    part_size      BIGINT       NOT NULL,
    page_count     INTEGER,
    next_page      INTEGER      NOT NULL DEFAULT 0,
    chunk_count    INTEGER      NOT NULL DEFAULT 0,
    failure_reason VARCHAR(300),
    created_at     TIMESTAMPTZ  NOT NULL,
    updated_at     TIMESTAMPTZ  NOT NULL,
    CONSTRAINT document_key_belongs_to_workspace
        CHECK (position('workspaces/' || workspace_id::text || '/' IN storage_key) > 0)
);

CREATE INDEX document_workspace_idx ON document (workspace_id, created_at DESC);
CREATE INDEX document_stale_upload_idx ON document (created_at) WHERE status = 'UPLOADING';
