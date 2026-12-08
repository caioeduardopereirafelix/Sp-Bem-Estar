CREATE TABLE citizen_account (
    id            BIGSERIAL PRIMARY KEY,
    email         TEXT        NOT NULL UNIQUE,
    reporter_id   UUID        NOT NULL UNIQUE,
    created_at    TIMESTAMPTZ NOT NULL,
    last_login_at TIMESTAMPTZ
);

CREATE TABLE login_code (
    id          BIGSERIAL PRIMARY KEY,
    email       TEXT        NOT NULL,
    code_hash   TEXT        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    attempts    INT         NOT NULL DEFAULT 0,
    consumed_at TIMESTAMPTZ
);
CREATE INDEX login_code_email_created_idx ON login_code (email, created_at DESC);

ALTER TABLE app_user ALTER COLUMN password_hash DROP NOT NULL;
UPDATE app_user SET password_hash = NULL;
