CREATE TABLE push_subscription (
    id             BIGSERIAL PRIMARY KEY,
    reporter_hash  TEXT NOT NULL,
    endpoint       TEXT NOT NULL UNIQUE,
    p256dh         TEXT NOT NULL,
    auth           TEXT NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_push_subscription_reporter ON push_subscription (reporter_hash, updated_at);
