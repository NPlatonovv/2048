package com.example.game2048.server.service;

import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.example.game2048.server.dto.request.SubmitScoreRequest;
import com.example.game2048.server.dto.response.LeaderboardEntryResponse;
import com.example.game2048.server.dto.response.LeaderboardResponse;
import com.example.game2048.server.entity.Board;
import com.example.game2048.server.entity.LeaderboardEntryId;
import com.example.game2048.server.exception.BoardConflictException;
import com.example.game2048.server.exception.BoardNotFoundException;
import com.example.game2048.server.exception.InvalidRequestException;
import com.example.game2048.server.exception.PlayerNotFoundException;
import com.example.game2048.server.mapper.LeaderboardMapper;
import com.example.game2048.server.repository.BoardRepository;
import com.example.game2048.server.repository.LeaderboardEntryRepository;
import com.example.game2048.server.repository.PlayerRepository;

@Service
public class LeaderboardService {

    private final BoardRepository boards;
    private final PlayerRepository players;
    private final LeaderboardEntryRepository entries;
    private final LeaderboardMapper mapper;
    private final ScoreProofVerifier proofVerifier;

    public LeaderboardService(BoardRepository boards, PlayerRepository players,
            LeaderboardEntryRepository entries, LeaderboardMapper mapper, ScoreProofVerifier proofVerifier) {
        this.boards = boards;
        this.players = players;
        this.entries = entries;
        this.mapper = mapper;
        this.proofVerifier = proofVerifier;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public LeaderboardResponse getLeaderboard(String boardId, UUID viewerId) {
        validateBoardId(boardId);
        Board board = boards.findById(boardId)
                .orElseThrow(() -> notFound(boardId));
        if (!board.isPublished() && !isOwner(board, viewerId)) {
            throw notFound(boardId);
        }
        return buildResponse(boardId, viewerId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LeaderboardResponse submitScore(UUID playerId, String boardId,
            SubmitScoreRequest request) {
        validateBoardId(boardId);
        if (playerId == null) {
            throw new InvalidRequestException("Player ID is required");
        }
        if (request == null || request.score() == null || request.score() < 0) {
            throw new InvalidRequestException("Score must be non-negative");
        }
        if (!players.existsById(playerId)) {
            throw new PlayerNotFoundException(playerId);
        }
        // Use the same board row lock as hideBoard and republishBoard.
        Board board = boards.findByIdForUpdate(boardId)
                .orElseThrow(() -> notFound(boardId));
        if (!board.isPublished()) {
            if (!isOwner(board, playerId)) {
                throw notFound(boardId);
            }
            throw new BoardConflictException("Hidden boards do not accept scores");
        }
        proofVerifier.verify(board, request);
        entries.recordBest(playerId, boardId, request.score());
        return buildResponse(boardId, playerId);
    }

    private LeaderboardResponse buildResponse(String boardId, UUID viewerId) {
        var top = entries.findRanking(boardId, PageRequest.of(0, 10));
        LeaderboardEntryResponse current = null;
        if (viewerId != null) {
            for (int i = 0; i < top.size(); i++) {
                if (viewerId.equals(top.get(i).getId().getPlayerId())) {
                    current = mapper.toEntryResponse(top.get(i), i + 1L);
                    break;
                }
            }
            if (current == null) {
                current = entries.findById(new LeaderboardEntryId(viewerId, boardId))
                        .map(entry -> mapper.toEntryResponse(entry,
                                entries.findPosition(boardId, viewerId)))
                        .orElse(null);
            }
        }
        return mapper.toResponse(boardId, top, current, entries.countById_BoardId(boardId));
    }

    private boolean isOwner(Board board, UUID playerId) {
        return playerId != null && board.isCustom() && board.getOwner() != null
                && playerId.equals(board.getOwner().getId());
    }

    private void validateBoardId(String id) {
        if (id == null || id.isBlank() || id.length() > 64
                || id.codePoints().anyMatch(Character::isISOControl)) {
            throw new InvalidRequestException("Invalid board ID");
        }
    }

    private BoardNotFoundException notFound(String id) {
        return new BoardNotFoundException("Board not found: " + id);
    }
}
