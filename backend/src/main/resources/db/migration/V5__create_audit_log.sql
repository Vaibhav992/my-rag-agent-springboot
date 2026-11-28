CREATE TABLE audit_log (
    id          UUID PRIMARY KEY,
    occurred_at TIMESTAMPTZ  NOT NULL,
    actor_id    UUID,
    action      VARCHAR(60)  NOT NULL,
    target_type VARCHAR(60),
    target_id   VARCHAR(100),
    ip_address  VARCHAR(64),
    details     JSONB        NOT NULL
);

CREATE INDEX audit_log_occurred_idx ON audit_log (occurred_at DESC);
CREATE INDEX audit_log_actor_idx ON audit_log (actor_id, occurred_at DESC);
CREATE INDEX audit_log_action_idx ON audit_log (action, occurred_at DESC);

CREATE FUNCTION reject_audit_log_change() RETURNS TRIGGER
    LANGUAGE plpgsql
AS
$$
BEGIN
    RAISE EXCEPTION 'audit_log is append-only';
END;
$$;

CREATE TRIGGER audit_log_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE
    ON audit_log
    FOR EACH STATEMENT
EXECUTE FUNCTION reject_audit_log_change();
