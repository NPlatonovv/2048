package com.example.game2048.server.mapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.example.game2048.server.dto.response.LeaderboardEntryResponse;
import com.example.game2048.server.dto.response.LeaderboardResponse;
import com.example.game2048.server.entity.Board;
import com.example.game2048.server.entity.LeaderboardEntry;
import com.example.game2048.server.entity.Player;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LeaderboardMapperTest {

    private final LeaderboardMapper mapper =
            new LeaderboardMapper();

    private static final Instant ACHIEVED_AT =
            Instant.parse("2026-01-01T12:00:00Z");

    @Test
    void shouldMapLeaderboardEntry() {

        LeaderboardEntry entry = createEntry(
                "square-4",
                "TestPlayer",
                2048L
        );

        LeaderboardEntryResponse response =
                mapper.toEntryResponse(
                        entry,
                        3L
                );

        assertEquals(
                3L,
                response.position()
        );

        assertEquals(
                entry.getId().getPlayerId(),
                response.playerId()
        );

        assertEquals(
                "TestPlayer",
                response.nickname()
        );

        assertEquals(
                2048L,
                response.bestScore()
        );

        assertEquals(
                ACHIEVED_AT,
                response.achievedAt()
        );
    }

    @Test
    void shouldRejectInvalidPosition() {

        LeaderboardEntry entry = createEntry(
                "square-4",
                "TestPlayer",
                2048L
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.toEntryResponse(
                        entry,
                        0L
                )
        );
    }

    @Test
    void shouldAssignSequentialRankingPositions() {

        List<LeaderboardEntry> entries = List.of(
                createEntry("square-4", "First", 512L),
                createEntry("square-4", "Second", 256L),
                createEntry("square-4", "Third", 128L)
        );

        LeaderboardResponse response =
                mapper.toResponse(
                        "square-4",
                        entries,
                        null,
                        3L
                );

        assertEquals(
                List.of(1L, 2L, 3L),
                response.topEntries()
                        .stream()
                        .map(LeaderboardEntryResponse::position)
                        .toList()
        );

        assertEquals(
                List.of(512L, 256L, 128L),
                response.topEntries()
                        .stream()
                        .map(LeaderboardEntryResponse::bestScore)
                        .toList()
        );
    }

    @Test
    void shouldMapCurrentPlayerOutsideTopTen() {

        LeaderboardEntry current = createEntry(
                "square-4",
                "CurrentPlayer",
                128L
        );

        LeaderboardEntryResponse currentResponse =
                mapper.toEntryResponse(
                        current,
                        24L
                );

        List<LeaderboardEntry> top =
                new ArrayList<>();

        for (int i = 0; i < 10; i++) {

            top.add(
                    createEntry(
                            "square-4",
                            "Player " + i,
                            2048L - i * 128L
                    )
            );
        }

        LeaderboardResponse response =
                mapper.toResponse(
                        "square-4",
                        top,
                        currentResponse,
                        42L
                );

        assertEquals(
                24L,
                response.currentPlayerEntry()
                        .position()
        );

        assertEquals(
                42L,
                response.totalPlayers()
        );

        assertEquals(
                10,
                response.topEntries().size()
        );
    }

    @Test
    void shouldMapEmptyLeaderboard() {

        LeaderboardResponse response =
                mapper.toResponse(
                        "hex-19",
                        List.of(),
                        null,
                        0L
                );

        assertEquals(
                "hex-19",
                response.boardId()
        );

        assertTrue(
                response.topEntries().isEmpty()
        );

        assertNull(
                response.currentPlayerEntry()
        );

        assertEquals(
                0L,
                response.totalPlayers()
        );
    }

    @Test
    void shouldRejectEntryFromAnotherBoard() {

        LeaderboardEntry entry = createEntry(
                "hex-19",
                "TestPlayer",
                2048L
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.toResponse(
                        "square-4",
                        List.of(entry),
                        null,
                        1L
                )
        );
    }

    @Test
    void shouldReturnImmutableTopEntries() {

        LeaderboardResponse response =
                mapper.toResponse(
                        "square-4",
                        List.of(),
                        null,
                        0L
                );

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.topEntries().clear()
        );
    }

    private LeaderboardEntry createEntry(
            String boardId,
            String nickname,
            long score
    ) {

        Player player = mock(Player.class);

        when(player.getId())
                .thenReturn(UUID.randomUUID());

        when(player.getNickname())
                .thenReturn(nickname);

        Board board = mock(Board.class);

        when(board.getId())
                .thenReturn(boardId);

        return new LeaderboardEntry(
                player,
                board,
                score,
                ACHIEVED_AT
        );
    }
}