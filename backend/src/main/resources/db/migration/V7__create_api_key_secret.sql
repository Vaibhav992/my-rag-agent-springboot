CREATE TABLE api_key_secret (
    id                UUID PRIMARY KEY,
    user_id           UUID        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    provider          VARCHAR(20) NOT NULL,
    ciphertext        BYTEA       NOT NULL,
    nonce             BYTEA       NOT NULL,
    wrapped_key       BYTEA       NOT NULL,
    wrapped_key_nonce BYTEA       NOT NULL,
    key_version       INTEGER     NOT NULL,
    last_four         VARCHAR(4)  NOT NULL,
    created_at        TIMESTAMPTZ NOT NULL,
    updated_at        TIMESTAMPTZ NOT NULL,
    UNIQUE (user_id, provider)
);

CREATE INDEX api_key_secret_version_idx ON api_key_secret (key_version);
