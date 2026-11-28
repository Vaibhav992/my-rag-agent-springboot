CREATE TABLE credit_account (
    user_id    UUID PRIMARY KEY REFERENCES app_user (id),
    balance    BIGINT      NOT NULL CHECK (balance >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE credit_ledger (
    id            UUID PRIMARY KEY,
    user_id       UUID         NOT NULL REFERENCES credit_account (user_id),
    type          VARCHAR(20)  NOT NULL,
    amount        BIGINT       NOT NULL,
    balance_after BIGINT       NOT NULL,
    operation_id  VARCHAR(100) NOT NULL,
    description   VARCHAR(200) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    UNIQUE (user_id, operation_id, type)
);

CREATE INDEX credit_ledger_user_idx ON credit_ledger (user_id, created_at DESC);

CREATE FUNCTION reject_credit_ledger_change() RETURNS TRIGGER
    LANGUAGE plpgsql
AS
$$
BEGIN
    RAISE EXCEPTION 'credit_ledger is append-only';
END;
$$;

CREATE TRIGGER credit_ledger_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE
    ON credit_ledger
    FOR EACH STATEMENT
EXECUTE FUNCTION reject_credit_ledger_change();

CREATE TABLE credit_reservation (
    id           UUID PRIMARY KEY,
    user_id      UUID         NOT NULL REFERENCES credit_account (user_id),
    operation_id VARCHAR(100) NOT NULL,
    amount       BIGINT       NOT NULL CHECK (amount > 0),
    status       VARCHAR(20)  NOT NULL,
    expires_at   TIMESTAMPTZ  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    closed_at    TIMESTAMPTZ,
    UNIQUE (user_id, operation_id)
);

CREATE INDEX credit_reservation_expiry_idx ON credit_reservation (expires_at) WHERE status = 'HELD';

CREATE TABLE provider_usage (
    id                UUID PRIMARY KEY,
    user_id           UUID           NOT NULL REFERENCES app_user (id),
    operation_id      VARCHAR(100)   NOT NULL,
    model             VARCHAR(100)   NOT NULL,
    key_source        VARCHAR(20)    NOT NULL,
    outcome           VARCHAR(20)    NOT NULL,
    input_tokens      BIGINT         NOT NULL,
    output_tokens     BIGINT         NOT NULL,
    provider_cost_usd NUMERIC(14, 8) NOT NULL,
    credits_charged   BIGINT         NOT NULL,
    created_at        TIMESTAMPTZ    NOT NULL,
    UNIQUE (user_id, operation_id)
);

CREATE INDEX provider_usage_created_idx ON provider_usage (created_at DESC);
