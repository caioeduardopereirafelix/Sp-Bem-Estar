CREATE TABLE issue_confirmation (
    id            BIGSERIAL PRIMARY KEY,
    issue_id      BIGINT NOT NULL REFERENCES issue (id),
    reporter_hash TEXT NOT NULL,
    still_there   BOOLEAN NOT NULL,
    confirmed_at  TIMESTAMPTZ NOT NULL,
    UNIQUE (issue_id, reporter_hash)
);
