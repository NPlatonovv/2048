CREATE TABLE refresh_sessions (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    token_hash CHAR(64) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT refresh_sessions_expiration CHECK (expires_at > created_at)
);
CREATE INDEX idx_refresh_sessions_player ON refresh_sessions(player_id);
CREATE INDEX idx_refresh_sessions_expiration ON refresh_sessions(expires_at);
