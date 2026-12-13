package com.example.game2048.server.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import com.example.game2048.server.dto.request.SubmitScoreRequest;
import com.example.game2048.server.entity.Board;
import com.example.game2048.server.exception.*;
import com.example.game2048.server.mapper.LeaderboardMapper;
import com.example.game2048.server.repository.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LeaderboardServiceTest {
    private final BoardRepository boards = mock(BoardRepository.class);
    private final PlayerRepository players = mock(PlayerRepository.class);
    private final LeaderboardEntryRepository entries = mock(LeaderboardEntryRepository.class);
    private final LeaderboardService service = new LeaderboardService(boards, players, entries, new LeaderboardMapper(), mock(ScoreProofVerifier.class));
    private final UUID playerId = UUID.randomUUID();

    @Test void rejectsInvalidScores() {
        assertThrows(InvalidRequestException.class, () -> service.submitScore(playerId, "square-4", null));
        assertThrows(InvalidRequestException.class, () -> service.submitScore(playerId, "square-4", new SubmitScoreRequest(null)));
        assertThrows(InvalidRequestException.class, () -> service.submitScore(playerId, "square-4", new SubmitScoreRequest(-1L)));
        verifyNoInteractions(boards, players, entries);
    }

    @Test void rejectsMissingPlayerId() {
        assertThrows(InvalidRequestException.class, () -> service.submitScore(null, "square-4", new SubmitScoreRequest(0L)));
        verifyNoInteractions(boards, players, entries);
    }

    @Test void rejectsInvalidBoardId() {
        assertThrows(InvalidRequestException.class, () -> service.getLeaderboard(" ", null));
        assertThrows(InvalidRequestException.class, () -> service.getLeaderboard(null, null));
        assertThrows(InvalidRequestException.class, () -> service.getLeaderboard("a".repeat(65), null));
        verifyNoInteractions(boards, players, entries);
    }

    @Test void rejectsUnknownPlayer() {
        assertThrows(PlayerNotFoundException.class, () -> service.submitScore(playerId, "square-4", new SubmitScoreRequest(10L)));
        verifyNoInteractions(boards, entries);
    }

    @Test void rejectsUnknownBoard() {
        when(boards.findById("missing")).thenReturn(Optional.empty());
        assertThrows(BoardNotFoundException.class, () -> service.getLeaderboard("missing", null));
        verifyNoInteractions(entries);
    }

    @Test void loadsEmptyPublicRanking() {
        Board board = mock(Board.class);
        when(board.isPublished()).thenReturn(true);
        when(boards.findById("square-4")).thenReturn(Optional.of(board));
        when(entries.findRanking("square-4", PageRequest.of(0, 10))).thenReturn(List.of());
        var result = service.getLeaderboard("square-4", null);
        assertEquals("square-4", result.boardId());
        assertTrue(result.topEntries().isEmpty());
        assertNull(result.currentPlayerEntry());
        assertEquals(0, result.totalPlayers());
        verify(entries).findRanking("square-4", PageRequest.of(0, 10));
    }

    @Test void rejectsHiddenBoardForGuest() {
        Board board = mock(Board.class);
        when(boards.findById("hidden")).thenReturn(Optional.of(board));
        assertThrows(BoardNotFoundException.class, () -> service.getLeaderboard("hidden", null));
        verifyNoInteractions(entries);
    }
}
