package com.example.game2048.server.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.game2048.server.dto.request.CellRequest;
import com.example.game2048.server.dto.request.PublishBoardRequest;
import com.example.game2048.server.dto.request.SubmitScoreRequest;
import com.example.game2048.server.entity.GridType;
import com.example.game2048.server.exception.BoardConflictException;
import com.example.game2048.server.exception.BoardNotFoundException;
import com.example.game2048.server.repository.BoardRepository;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class LeaderboardServiceIntegrationTest {
    @Autowired LeaderboardService service;
    @Autowired PlayerService players;
    @Autowired BoardService boards;
    @Autowired BoardRepository boardRepository;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transactions;
    private final List<UUID> createdPlayers = new ArrayList<>();
    private final List<String> createdBoards = new ArrayList<>();
    private UUID owner;
    private String boardId;

    @BeforeEach void setup() {
        assertEquals("game2048_test", jdbc.queryForObject("SELECT current_database()", String.class));
        owner = createPlayer();
        boardId = createBoard();
    }

    @AfterEach void cleanup() {
        for (UUID id : createdPlayers) {
            jdbc.update("DELETE FROM leaderboard_entries WHERE player_id = ?", id);
        }
        for (String id : createdBoards) {
            jdbc.update("DELETE FROM boards WHERE id = ? AND owner_id = ?", id, owner);
        }
        for (UUID id : createdPlayers) {
            jdbc.update("DELETE FROM players WHERE id = ?", id);
        }
    }

    private UUID createPlayer() {
        UUID id = players.getOrCreatePlayer("test-leaderboard-" + UUID.randomUUID()).id();
        createdPlayers.add(id);
        return id;
    }

    private String createBoard() {
        String id = UUID.randomUUID().toString();
        var cells = new ArrayList<CellRequest>();
        for (int x = 0; x < 3; x++) for (int y = 0; y < 3; y++) cells.add(new CellRequest(x, y));
        createdBoards.add(id);
        boards.publishBoard(owner, new PublishBoardRequest(id, "Ranking Test", GridType.SQUARE, cells));
        return id;
    }

    private void submit(UUID player, String board, long score) {
        service.submitScore(player, board, new SubmitScoreRequest(score));
    }

    @Test void savesFirstScoreAndReturnsCurrentPosition() {
        var result = service.submitScore(owner, boardId, new SubmitScoreRequest(128L));
        assertEquals(1, result.totalPlayers());
        assertEquals(128, result.currentPlayerEntry().bestScore());
        assertEquals(1, result.currentPlayerEntry().position());
        assertEquals(result.topEntries().getFirst(), result.currentPlayerEntry());
        assertNotNull(result.currentPlayerEntry().achievedAt());
    }

    @Test void keepsBestAndTimestampForEqualOrLowerScores() {
        submit(owner, boardId, 512);
        var first = service.getLeaderboard(boardId, owner).currentPlayerEntry();
        submit(owner, boardId, 512);
        submit(owner, boardId, 128);
        assertEquals(first, service.getLeaderboard(boardId, owner).currentPlayerEntry());
        assertEquals(1, service.getLeaderboard(boardId, owner).totalPlayers());
    }

    @Test void updatesBestAndAchievementTime() {
        submit(owner, boardId, 128);
        jdbc.update("UPDATE leaderboard_entries SET achieved_at = TIMESTAMPTZ '2000-01-01 00:00:00+00' WHERE player_id = ? AND board_id = ?", owner, boardId);
        var first = service.getLeaderboard(boardId, owner).currentPlayerEntry();
        submit(owner, boardId, 256);
        var second = service.getLeaderboard(boardId, owner).currentPlayerEntry();
        assertEquals(256, second.bestScore());
        assertTrue(second.achievedAt().isAfter(first.achievedAt()));
    }

    @Test void supportsZeroAndLongScoreOnStandardBoard() {
        submit(owner, "square-4", 0);
        assertEquals(0, service.getLeaderboard("square-4", owner).currentPlayerEntry().bestScore());
        submit(owner, "square-4", Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, service.getLeaderboard("square-4", owner).currentPlayerEntry().bestScore());
    }

    @Test void returnsTopTenAndPositionOutsideTopTen() {
        submit(owner, boardId, 1);
        for (int i = 1; i <= 12; i++) submit(createPlayer(), boardId, i * 100L);
        var result = service.getLeaderboard(boardId, owner);
        assertEquals(13, result.totalPlayers());
        assertEquals(10, result.topEntries().size());
        assertEquals(1200, result.topEntries().getFirst().bestScore());
        assertEquals(300, result.topEntries().getLast().bestScore());
        assertEquals(13, result.currentPlayerEntry().position());
    }

    @Test void resolvesEqualScoresByTimeThenUuidIncludingOutsideTopTen() {
        var tied = new ArrayList<UUID>();
        for (int i = 0; i < 11; i++) {
            UUID id = createPlayer();
            tied.add(id);
            submit(id, boardId, 500);
        }
        submit(owner, boardId, 500);
        jdbc.update("UPDATE leaderboard_entries SET achieved_at = TIMESTAMPTZ '2026-01-02 00:00:00+00' WHERE board_id = ?", boardId);
        jdbc.update("UPDATE leaderboard_entries SET achieved_at = TIMESTAMPTZ '2026-01-01 00:00:00+00' WHERE board_id = ? AND player_id = ?", boardId, owner);
        var ordered = tied.stream().map(UUID::toString).sorted().toList();
        UUID last = UUID.fromString(ordered.getLast());
        var result = service.getLeaderboard(boardId, last);
        assertEquals(owner, result.topEntries().getFirst().playerId());
        assertEquals(ordered.subList(0, 9), result.topEntries().subList(1, 10).stream().map(e -> e.playerId().toString()).toList());
        assertEquals(12, result.currentPlayerEntry().position());
    }

    @Test void isolatesBoardsAndSupportsAnonymousAndUnrankedReaders() {
        submit(owner, boardId, 256);
        String second = createBoard();
        submit(owner, second, 128);
        assertEquals(256, service.getLeaderboard(boardId, owner).currentPlayerEntry().bestScore());
        assertEquals(128, service.getLeaderboard(second, owner).currentPlayerEntry().bestScore());
        assertNull(service.getLeaderboard(boardId, null).currentPlayerEntry());
        assertNull(service.getLeaderboard(boardId, createPlayer()).currentPlayerEntry());
    }

    @Test void hiddenBoardRejectsScoresAndPreservesExistingRecords() {
        UUID other = createPlayer();
        submit(other, boardId, 128);
        boards.hideBoard(owner, boardId);
        assertThrows(BoardConflictException.class, () -> submit(owner, boardId, 256));
        assertThrows(BoardNotFoundException.class, () -> submit(other, boardId, 256));
        assertThrows(BoardNotFoundException.class, () -> service.getLeaderboard(boardId, null));
        assertEquals(128, service.getLeaderboard(boardId, owner).topEntries().getFirst().bestScore());
        boards.republishBoard(owner, boardId);
        submit(other, boardId, 256);
        assertEquals(256, service.getLeaderboard(boardId, other).currentPlayerEntry().bestScore());
    }

    @Test void concurrentSubmissionsKeepHighestScore() throws Exception {
        var executor = Executors.newFixedThreadPool(4);
        var start = new CountDownLatch(1);
        try {
            var futures = new ArrayList<java.util.concurrent.Future<?>>();
            for (long score : List.of(128L, 4096L, 512L, 2048L)) {
                futures.add(executor.submit(() -> {
                    if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Start timed out");
                    submit(owner, boardId, score);
                    return null;
                }));
            }
            start.countDown();
            for (var future : futures) future.get(30, TimeUnit.SECONDS);
            var result = service.getLeaderboard(boardId, owner);
            assertEquals(1, result.totalPlayers());
            assertEquals(4096, result.currentPlayerEntry().bestScore());
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));
        }
    }

    @Test void submissionWaitingForHideCannotSaveScore() throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        var hidden = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var started = new CountDownLatch(1);
        try {
            var hide = executor.submit(() -> transactions.executeWithoutResult(status -> {
                boardRepository.findByIdForUpdate(boardId).orElseThrow();
                boards.hideBoard(owner, boardId);
                hidden.countDown();
                try {
                    if (!release.await(15, TimeUnit.SECONDS)) throw new IllegalStateException("Release timed out");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(ex);
                }
            }));
            assertTrue(hidden.await(10, TimeUnit.SECONDS));
            var score = executor.submit(() -> {
                started.countDown();
                assertThrows(BoardConflictException.class, () -> submit(owner, boardId, 512));
            });
            assertTrue(started.await(10, TimeUnit.SECONDS));
            release.countDown();
            hide.get(30, TimeUnit.SECONDS);
            score.get(30, TimeUnit.SECONDS);
            assertEquals(0, service.getLeaderboard(boardId, owner).totalPlayers());
        } finally {
            release.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));
        }
    }
}
