CREATE TABLE refresh_tokens (
                                id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                user_id     BIGINT      NOT NULL REFERENCES users(id),
                                token_hash  VARCHAR(64) NOT NULL,
                                family_id   UUID        NOT NULL,
                                expires_at  TIMESTAMPTZ NOT NULL,
                                revoked_at  TIMESTAMPTZ,
                                created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
                                CONSTRAINT uq_refresh_token_hash UNIQUE (token_hash)
);

CREATE INDEX idx_refresh_user   ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_family ON refresh_tokens (family_id);