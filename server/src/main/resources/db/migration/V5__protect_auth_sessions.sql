CREATE TABLE refresh_used_tokens (
    token_hash CHAR(64) PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES refresh_sessions(id) ON DELETE CASCADE,
    used_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp()
);
CREATE INDEX idx_refresh_used_session ON refresh_used_tokens(session_id);
CREATE INDEX idx_refresh_used_time ON refresh_used_tokens(used_at);

CREATE TABLE auth_login_challenges (
    nonce_hash CHAR(64) PRIMARY KEY,
    expires_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_auth_challenge_expiration ON auth_login_challenges(expires_at);
