CREATE TABLE reporter_refresh_token (
    id           UUID PRIMARY KEY,
    reporter_id  UUID NOT NULL,
    token_hash   TEXT NOT NULL UNIQUE CHECK (length(token_hash) = 64),
    issued_at    TIMESTAMPTZ NOT NULL,
    expires_at   TIMESTAMPTZ NOT NULL,
    used_at      TIMESTAMPTZ,
    revoked_at   TIMESTAMPTZ,
    CHECK (expires_at > issued_at)
);

CREATE INDEX idx_refresh_token_reporter ON reporter_refresh_token (reporter_id) WHERE revoked_at IS NULL;
CREATE INDEX idx_refresh_token_expires ON reporter_refresh_token (expires_at);

CREATE TABLE blocked_reporter (
    reporter_hash  TEXT PRIMARY KEY,
    blocked_at     TIMESTAMPTZ NOT NULL,
    blocked_by     BIGINT NOT NULL REFERENCES app_user (id),
    report_id      BIGINT REFERENCES report (id)
);
