CREATE TABLE chat (
    id           UUID PRIMARY KEY,
    workspace_id UUID         NOT NULL REFERENCES workspace (id) ON DELETE CASCADE,
    user_id      UUID         NOT NULL REFERENCES app_user (id),
    title        VARCHAR(150) NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL
);

CREATE INDEX chat_owner_idx ON chat (workspace_id, user_id, created_at DESC);

CREATE TABLE chat_document (
    chat_id     UUID NOT NULL REFERENCES chat (id) ON DELETE CASCADE,
    document_id UUID NOT NULL REFERENCES document (id) ON DELETE CASCADE,
    PRIMARY KEY (chat_id, document_id)
);

CREATE TABLE chat_message (
    id         UUID PRIMARY KEY,
    chat_id    UUID        NOT NULL REFERENCES chat (id) ON DELETE CASCADE,
    role       VARCHAR(20) NOT NULL,
    status     VARCHAR(20) NOT NULL,
    content    TEXT        NOT NULL,
    citations  JSONB       NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX chat_message_chat_idx ON chat_message (chat_id, created_at);

CREATE TABLE ai_interaction (
    id             UUID PRIMARY KEY,
    user_id        UUID          NOT NULL REFERENCES app_user (id),
    workspace_id   UUID          NOT NULL,
    chat_id        UUID,
    message_id     UUID,
    question       TEXT          NOT NULL,
    answer         TEXT,
    outcome        VARCHAR(20)   NOT NULL,
    reason         VARCHAR(200),
    sources        JSONB         NOT NULL,
    model          VARCHAR(100),
    key_source     VARCHAR(20),
    input_tokens   BIGINT        NOT NULL,
    output_tokens  BIGINT        NOT NULL,
    credits        BIGINT        NOT NULL,
    confidence     NUMERIC(4, 3),
    verifier       VARCHAR(100),
    latency_millis BIGINT        NOT NULL,
    flagged_at     TIMESTAMPTZ,
    review_label   VARCHAR(30),
    reviewed_by    UUID,
    reviewed_at    TIMESTAMPTZ,
    created_at     TIMESTAMPTZ   NOT NULL
);

CREATE INDEX ai_interaction_created_idx ON ai_interaction (created_at DESC);
CREATE INDEX ai_interaction_review_idx ON ai_interaction (created_at)
    WHERE review_label IS NULL AND (outcome = 'WITHHELD' OR flagged_at IS NOT NULL);
