CREATE TABLE credit_purchase (
    id                UUID PRIMARY KEY,
    user_id           UUID        NOT NULL REFERENCES app_user (id),
    pack_id           VARCHAR(40) NOT NULL,
    credits           BIGINT      NOT NULL CHECK (credits > 0),
    amount_minor      BIGINT      NOT NULL CHECK (amount_minor > 0),
    currency          VARCHAR(3)  NOT NULL,
    status            VARCHAR(20) NOT NULL,
    stripe_session_id VARCHAR(255) UNIQUE,
    created_at        TIMESTAMPTZ NOT NULL,
    completed_at      TIMESTAMPTZ
);

CREATE INDEX credit_purchase_user_idx ON credit_purchase (user_id, created_at DESC);
