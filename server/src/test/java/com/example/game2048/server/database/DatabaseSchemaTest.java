package com.example.game2048.server.database;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DatabaseSchemaTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldCreateAllApplicationTables() {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_type = 'BASE TABLE'
                  AND table_name IN (
                      'players',
                      'boards',
                      'board_cells',
                      'leaderboard_entries',
                      'refresh_sessions',
                      'refresh_used_tokens',
                      'auth_login_challenges'
                  )
                """,
                Long.class
        );

        assertEquals(7L, count);
    }

    @Test
    void shouldApplyAllSchemaMigrations() {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM flyway_schema_history
                WHERE version IN ('1', '2', '3', '4', '5')
                  AND success = TRUE
                """,
                Long.class
        );

        assertEquals(5L, count);
    }

    @Test
    void shouldCreatePlayer() {

        UUID playerId = insertPlayer();

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM players
                WHERE id = ?
                """,
                Long.class,
                playerId
        );

        assertEquals(1L, count);
    }

    @Test
    void shouldGeneratePlayerIdentifier() {

        UUID playerId = jdbcTemplate.queryForObject(
                """
                INSERT INTO players (
                    google_subject,
                    nickname
                )
                VALUES (?, ?)
                RETURNING id
                """,
                UUID.class,
                UUID.randomUUID().toString(),
                "TestPlayer"
        );

        assertNotNull(playerId);
    }

    @Test
    void shouldRejectDuplicateGoogleSubject() {

        String subject = UUID.randomUUID().toString();

        jdbcTemplate.update(
                """
                INSERT INTO players (
                    google_subject,
                    nickname
                )
                VALUES (?, ?)
                """,
                subject,
                "FirstPlayer"
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        INSERT INTO players (
                            google_subject,
                            nickname
                        )
                        VALUES (?, ?)
                        """,
                        subject,
                        "SecondPlayer"
                )
        );
    }

    @Test
    void shouldRejectBlankNickname() {

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        INSERT INTO players (
                            google_subject,
                            nickname
                        )
                        VALUES (?, ?)
                        """,
                        UUID.randomUUID().toString(),
                        "   "
                )
        );
    }

    @Test
    void shouldRejectBlankGoogleSubject() {

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        INSERT INTO players (
                            google_subject,
                            nickname
                        )
                        VALUES (?, ?)
                        """,
                        "   ",
                        "TestPlayer"
                )
        );
    }

    @Test
    void shouldAllowDuplicateNicknames() {

        String nickname = "Player_" + UUID.randomUUID();

        jdbcTemplate.update(
                """
                INSERT INTO players (
                    google_subject,
                    nickname
                )
                VALUES (?, ?), (?, ?)
                """,
                UUID.randomUUID().toString(),
                nickname,
                UUID.randomUUID().toString(),
                nickname
        );

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM players
                WHERE nickname = ?
                """,
                Long.class,
                nickname
        );

        assertEquals(2L, count);
    }

    @Test
    void shouldCreatePublishedCustomBoard() {

        UUID playerId = insertPlayer();

        String boardId = insertCustomBoard(
                playerId,
                "PUBLISHED"
        );

        String status = jdbcTemplate.queryForObject(
                """
                SELECT status
                FROM boards
                WHERE id = ?
                """,
                String.class,
                boardId
        );

        assertEquals("PUBLISHED", status);
    }

    @Test
    void shouldCreateHiddenCustomBoard() {

        UUID playerId = insertPlayer();

        String boardId = insertCustomBoard(
                playerId,
                "HIDDEN"
        );

        String status = jdbcTemplate.queryForObject(
                """
                SELECT status
                FROM boards
                WHERE id = ?
                """,
                String.class,
                boardId
        );

        assertEquals("HIDDEN", status);
    }

    @Test
    void shouldRejectCustomBoardWithoutOwner() {

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertBoard(
                        UUID.randomUUID().toString(),
                        null,
                        "SQUARE",
                        "CUSTOM",
                        "PUBLISHED"
                )
        );
    }

    @Test
    void shouldRejectStandardBoardWithOwner() {

        UUID playerId = insertPlayer();

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertBoard(
                        UUID.randomUUID().toString(),
                        playerId,
                        "SQUARE",
                        "STANDARD",
                        "PUBLISHED"
                )
        );
    }

    @Test
    void shouldRejectHiddenStandardBoard() {

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertBoard(
                        UUID.randomUUID().toString(),
                        null,
                        "SQUARE",
                        "STANDARD",
                        "HIDDEN"
                )
        );
    }

    @Test
    void shouldRejectDraftBoardStatus() {

        UUID playerId = insertPlayer();

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertCustomBoard(
                        playerId,
                        "DRAFT"
                )
        );
    }

    @Test
    void shouldRejectUnsupportedGridType() {

        UUID playerId = insertPlayer();

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertBoard(
                        UUID.randomUUID().toString(),
                        playerId,
                        "TRIANGULAR",
                        "CUSTOM",
                        "PUBLISHED"
                )
        );
    }

    @Test
    void shouldRejectUnsupportedBoardType() {

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertBoard(
                        UUID.randomUUID().toString(),
                        null,
                        "SQUARE",
                        "UNKNOWN",
                        "PUBLISHED"
                )
        );
    }

    @Test
    void shouldRejectNonExistingBoardOwner() {

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertCustomBoard(
                        UUID.randomUUID(),
                        "PUBLISHED"
                )
        );
    }

    @Test
    void shouldRejectDuplicateCellCoordinates() {

        UUID playerId = insertPlayer();

        String boardId = insertCustomBoard(
                playerId,
                "PUBLISHED"
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertCell(boardId, 0, 0)
        );
    }

    @Test
    void shouldAllowNegativeCellCoordinates() {

        UUID playerId = insertPlayer();

        String boardId = UUID.randomUUID().toString();

        insertBoard(
                boardId,
                playerId,
                "HEXAGONAL",
                "CUSTOM",
                "PUBLISHED"
        );

        insertCell(boardId, -1, 1);

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM board_cells
                WHERE board_id = ?
                  AND x = -1
                  AND y = 1
                """,
                Long.class,
                boardId
        );

        assertEquals(1L, count);
    }

    @Test
    void shouldRejectCellWithoutBoard() {

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertCell(
                        UUID.randomUUID().toString(),
                        0,
                        0
                )
        );
    }

    @Test
    void shouldDeleteCellsWhenBoardIsDeleted() {

        UUID playerId = insertPlayer();

        String boardId = insertCustomBoard(
                playerId,
                "PUBLISHED"
        );

        jdbcTemplate.update(
                """
                DELETE FROM boards
                WHERE id = ?
                """,
                boardId
        );

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM board_cells
                WHERE board_id = ?
                """,
                Long.class,
                boardId
        );

        assertEquals(0L, count);
    }

    @Test
    void shouldCreateLeaderboardEntry() {

        UUID playerId = insertPlayer();

        insertLeaderboardEntry(
                playerId,
                "square-4",
                2048L
        );

        Long score = jdbcTemplate.queryForObject(
                """
                SELECT best_score
                FROM leaderboard_entries
                WHERE player_id = ?
                  AND board_id = ?
                """,
                Long.class,
                playerId,
                "square-4"
        );

        assertEquals(2048L, score);
    }

    @Test
    void shouldSupportLongScore() {

        UUID playerId = insertPlayer();

        long expectedScore = 4_294_967_296L;

        insertLeaderboardEntry(
                playerId,
                "square-4",
                expectedScore
        );

        Long score = jdbcTemplate.queryForObject(
                """
                SELECT best_score
                FROM leaderboard_entries
                WHERE player_id = ?
                  AND board_id = ?
                """,
                Long.class,
                playerId,
                "square-4"
        );

        assertEquals(expectedScore, score);
    }

    @Test
    void shouldRejectNegativeScore() {

        UUID playerId = insertPlayer();

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertLeaderboardEntry(
                        playerId,
                        "square-4",
                        -1L
                )
        );
    }

    @Test
    void shouldRejectDuplicateLeaderboardEntry() {

        UUID playerId = insertPlayer();

        insertLeaderboardEntry(
                playerId,
                "square-4",
                128L
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertLeaderboardEntry(
                        playerId,
                        "square-4",
                        256L
                )
        );
    }

    @Test
    void shouldAllowRecordsForDifferentBoards() {

        UUID playerId = insertPlayer();

        insertLeaderboardEntry(
                playerId,
                "square-4",
                128L
        );

        insertLeaderboardEntry(
                playerId,
                "hex-19",
                256L
        );

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM leaderboard_entries
                WHERE player_id = ?
                """,
                Long.class,
                playerId
        );

        assertEquals(2L, count);
    }

    @Test
    void shouldRejectLeaderboardEntryWithoutPlayer() {

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertLeaderboardEntry(
                        UUID.randomUUID(),
                        "square-4",
                        128L
                )
        );
    }

    @Test
    void shouldRejectLeaderboardEntryWithoutBoard() {

        UUID playerId = insertPlayer();

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertLeaderboardEntry(
                        playerId,
                        UUID.randomUUID().toString(),
                        128L
                )
        );
    }

    @Test
    void shouldPreventDeletingBoardWithRecords() {

        UUID playerId = insertPlayer();

        String boardId = insertCustomBoard(
                playerId,
                "PUBLISHED"
        );

        insertLeaderboardEntry(
                playerId,
                boardId,
                128L
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        DELETE FROM boards
                        WHERE id = ?
                        """,
                        boardId
                )
        );
    }

    @Test
    void shouldPreventDeletingPlayerWithBoards() {

        UUID playerId = insertPlayer();

        insertCustomBoard(
                playerId,
                "PUBLISHED"
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        DELETE FROM players
                        WHERE id = ?
                        """,
                        playerId
                )
        );
    }

    @Test
    void shouldPreventDeletingPlayerWithRecords() {

        UUID playerId = insertPlayer();

        insertLeaderboardEntry(
                playerId,
                "square-4",
                128L
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        DELETE FROM players
                        WHERE id = ?
                        """,
                        playerId
                )
        );
    }

    @Test
    void shouldCreateApplicationIndexes() {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM pg_indexes
                WHERE schemaname = 'public'
                  AND indexname IN (
                      'idx_boards_owner_created',
                      'idx_boards_published_custom',
                      'idx_leaderboard_entries_ranking'
                  )
                """,
                Long.class
        );

        assertEquals(3L, count);
    }

    private UUID insertPlayer() {

        UUID id = UUID.randomUUID();

        jdbcTemplate.update(
                """
                INSERT INTO players (
                    id,
                    google_subject,
                    nickname
                )
                VALUES (?, ?, ?)
                """,
                id,
                UUID.randomUUID().toString(),
                "TestPlayer"
        );

        return id;
    }

    private String insertCustomBoard(
            UUID ownerId,
            String status
    ) {

        String boardId = UUID.randomUUID().toString();

        insertBoard(
                boardId,
                ownerId,
                "SQUARE",
                "CUSTOM",
                status
        );

        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                insertCell(boardId, x, y);
            }
        }

        return boardId;
    }

    private void insertBoard(
            String boardId,
            UUID ownerId,
            String gridType,
            String boardType,
            String status
    ) {

        jdbcTemplate.update(
                """
                INSERT INTO boards (
                    id,
                    owner_id,
                    name,
                    grid_type,
                    board_type,
                    status
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                boardId,
                ownerId,
                "Test Board",
                gridType,
                boardType,
                status
        );
    }

    private void insertCell(
            String boardId,
            int x,
            int y
    ) {

        jdbcTemplate.update(
                """
                INSERT INTO board_cells (
                    board_id,
                    x,
                    y
                )
                VALUES (?, ?, ?)
                """,
                boardId,
                x,
                y
        );
    }

    private void insertLeaderboardEntry(
            UUID playerId,
            String boardId,
            long score
    ) {

        jdbcTemplate.update(
                """
                INSERT INTO leaderboard_entries (
                    player_id,
                    board_id,
                    best_score
                )
                VALUES (?, ?, ?)
                """,
                playerId,
                boardId,
                score
        );
    }
}