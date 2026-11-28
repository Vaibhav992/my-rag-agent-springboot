CREATE TABLE user_identity (
    id               UUID PRIMARY KEY,
    user_id          UUID         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    provider         VARCHAR(20)  NOT NULL,
    provider_user_id VARCHAR(255) NOT NULL,
    created_at       TIMESTAMPTZ  NOT NULL,
    UNIQUE (provider, provider_user_id)
);

CREATE INDEX user_identity_user_idx ON user_identity (user_id);
