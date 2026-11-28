CREATE TABLE agent_run (
    id             UUID PRIMARY KEY,
    workspace_id   UUID          NOT NULL REFERENCES workspace (id) ON DELETE CASCADE,
    user_id        UUID          NOT NULL REFERENCES app_user (id),
    goal           TEXT          NOT NULL,
    document_ids   JSONB         NOT NULL,
    status         VARCHAR(20)   NOT NULL,
    result         TEXT,
    citations      JSONB         NOT NULL,
    failure_reason VARCHAR(300),
    confidence     NUMERIC(4, 3),
    credits        BIGINT        NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ   NOT NULL,
    started_at     TIMESTAMPTZ,
    finished_at    TIMESTAMPTZ
);

CREATE INDEX agent_run_owner_idx ON agent_run (workspace_id, user_id, created_at DESC);

CREATE TABLE agent_step (
    id         UUID PRIMARY KEY,
    run_id     UUID         NOT NULL REFERENCES agent_run (id) ON DELETE CASCADE,
    number     INTEGER      NOT NULL,
    tool       VARCHAR(60)  NOT NULL,
    arguments  VARCHAR(500) NOT NULL,
    outcome    VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    UNIQUE (run_id, number)
);
