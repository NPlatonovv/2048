CREATE TABLE players (
    id UUID NOT NULL DEFAULT gen_random_uuid(),

    google_subject VARCHAR(255) NOT NULL,

    nickname VARCHAR(50) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_players
        PRIMARY KEY (id),

    CONSTRAINT uq_players_google_subject
        UNIQUE (google_subject),

    CONSTRAINT chk_players_google_subject
        CHECK (
            CHAR_LENGTH(BTRIM(google_subject)) > 0
        ),

    CONSTRAINT chk_players_nickname
        CHECK (
            CHAR_LENGTH(BTRIM(nickname)) BETWEEN 1 AND 50
        ),

    CONSTRAINT chk_players_timestamps
        CHECK (updated_at >= created_at)
);


CREATE TABLE boards (
    id VARCHAR(64) NOT NULL,

    owner_id UUID,

    name VARCHAR(50) NOT NULL,

    grid_type VARCHAR(16) NOT NULL,

    board_type VARCHAR(16) NOT NULL,

    status VARCHAR(16) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_boards
        PRIMARY KEY (id),

    CONSTRAINT fk_boards_owner
        FOREIGN KEY (owner_id)
        REFERENCES players (id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_boards_id
        CHECK (
            CHAR_LENGTH(BTRIM(id)) > 0
        ),

    CONSTRAINT chk_boards_name
        CHECK (
            CHAR_LENGTH(BTRIM(name)) BETWEEN 1 AND 50
        ),

    CONSTRAINT chk_boards_grid_type
        CHECK (
            grid_type IN ('SQUARE', 'HEXAGONAL')
        ),

    CONSTRAINT chk_boards_board_type
        CHECK (
            board_type IN ('STANDARD', 'CUSTOM')
        ),

    CONSTRAINT chk_boards_status
        CHECK (
            status IN ('PUBLISHED', 'HIDDEN')
        ),

    CONSTRAINT chk_boards_owner_and_type
        CHECK (
            (
                board_type = 'STANDARD'
                AND owner_id IS NULL
            )
            OR
            (
                board_type = 'CUSTOM'
                AND owner_id IS NOT NULL
            )
        ),

    CONSTRAINT chk_boards_standard_status
        CHECK (
            board_type <> 'STANDARD'
            OR status = 'PUBLISHED'
        ),

    CONSTRAINT chk_boards_timestamps
        CHECK (updated_at >= created_at)
);


CREATE TABLE board_cells (
    board_id VARCHAR(64) NOT NULL,

    x INTEGER NOT NULL,

    y INTEGER NOT NULL,

    CONSTRAINT pk_board_cells
        PRIMARY KEY (board_id, x, y),

    CONSTRAINT fk_board_cells_board
        FOREIGN KEY (board_id)
        REFERENCES boards (id)
        ON DELETE CASCADE
);


CREATE TABLE leaderboard_entries (
    player_id UUID NOT NULL,

    board_id VARCHAR(64) NOT NULL,

    best_score BIGINT NOT NULL,

    achieved_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_leaderboard_entries
        PRIMARY KEY (player_id, board_id),

    CONSTRAINT fk_leaderboard_entries_player
        FOREIGN KEY (player_id)
        REFERENCES players (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_leaderboard_entries_board
        FOREIGN KEY (board_id)
        REFERENCES boards (id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_leaderboard_entries_score
        CHECK (best_score >= 0)
);


CREATE INDEX idx_boards_owner_created
    ON boards (
        owner_id,
        created_at DESC,
        id ASC
    );


CREATE INDEX idx_boards_published_custom
    ON boards (
        created_at DESC,
        id ASC
    )
    WHERE board_type = 'CUSTOM'
      AND status = 'PUBLISHED';


CREATE INDEX idx_leaderboard_entries_ranking
    ON leaderboard_entries (
        board_id,
        best_score DESC,
        achieved_at ASC,
        player_id ASC
    );