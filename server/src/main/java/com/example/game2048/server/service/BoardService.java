package com.example.game2048.server.service;

import java.util.*;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import com.example.game2048.server.dto.request.*;
import com.example.game2048.server.dto.response.*;
import com.example.game2048.server.entity.*;
import com.example.game2048.server.exception.*;
import com.example.game2048.server.mapper.BoardMapper;
import com.example.game2048.server.repository.*;
import com.example.game2048.server.validation.BoardGeometryValidator;

@Service
@Transactional(readOnly = true)
public class BoardService {
    private final BoardRepository boards;
    private final BoardCellRepository cells;
    private final PlayerRepository players;
    private final BoardMapper mapper;
    private final BoardGeometryValidator geometry;
    private final Validator validator;
    private final EntityManager em;

    public BoardService(BoardRepository boards, BoardCellRepository cells,
            PlayerRepository players, BoardMapper mapper,
            BoardGeometryValidator geometry, Validator validator, EntityManager em) {
        this.boards = boards;
        this.cells = cells;
        this.players = players;
        this.mapper = mapper;
        this.geometry = geometry;
        this.validator = validator;
        this.em = em;
    }

    public List<BoardSummaryResponse> getStandardBoards() {
        return summaries(boards.findAllByBoardTypeOrderByIdAsc(BoardType.STANDARD));
    }

    public List<BoardSummaryResponse> getMyBoards(UUID playerId) {
        requirePlayer(playerId);
        return summaries(boards.findAllByOwner_IdOrderByCreatedAtDescIdAsc(playerId));
    }

    public BoardPageResponse browseBoards(String search, int page, int size) {
        if (page < 0 || size < 1 || size > 50 || (long) page * size > Integer.MAX_VALUE) {
            throw new InvalidRequestException("Invalid pagination");
        }
        String query = search == null ? "" : search.strip();
        if (query.length() > 50 || query.codePoints().anyMatch(Character::isISOControl)) {
            throw new InvalidRequestException("Invalid search query");
        }
        PageRequest pageable = PageRequest.of(page, size);
        Page<Board> result = query.isEmpty()
                ? boards.findAllByBoardTypeAndStatusOrderByCreatedAtDescIdAsc(
                        BoardType.CUSTOM, BoardStatus.PUBLISHED, pageable)
                : boards.findAllByBoardTypeAndStatusAndNameContainingIgnoreCaseOrderByCreatedAtDescIdAsc(
                        BoardType.CUSTOM, BoardStatus.PUBLISHED, query, pageable);
        return new BoardPageResponse(summaries(result.getContent()), page, size,
                result.getTotalElements(), result.getTotalPages());
    }

    public BoardDetailsResponse getBoard(String boardId, UUID viewerId) {
        Board board = boards.findById(requireBoardId(boardId))
                .orElseThrow(() -> notFound(boardId));
        if (!board.isPublished() && !isOwner(board, viewerId)) {
            throw notFound(boardId);
        }
        return details(board);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BoardDetailsResponse publishBoard(UUID playerId, PublishBoardRequest request) {
        if (request == null || !validator.validate(request).isEmpty()) {
            throw new InvalidRequestException("Invalid board publication request");
        }
        String name = request.name().strip();
        if (name.isBlank() || request.name().codePoints().anyMatch(Character::isISOControl)) {
            throw new InvalidRequestException("Invalid board name");
        }
        try {
            geometry.validate(request.gridType(), request.cells());
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException(ex.getMessage());
        }
        requirePlayer(playerId);
        // Atomic insert: a retry or concurrent publication cannot overwrite a board.
        int inserted = boards.insertCustomIfAbsent(request.id(), playerId, name,
                request.gridType().name());
        Board board = boards.findByIdForUpdate(request.id()).orElseThrow();
        if (inserted == 0) {
            requireOwner(board, playerId);
            List<BoardCell> existing = loadCells(board);
            Set<CellRequest> coordinates = existing.stream()
                    .map(c -> new CellRequest(c.getX(), c.getY())).collect(Collectors.toSet());
            if (!board.getName().equals(name) || board.getGridType() != request.gridType()
                    || !coordinates.equals(new HashSet<>(request.cells()))) {
                throw new BoardConflictException("Published board definition cannot be changed");
            }
            // Retrying an initial publication must not unhide a board.
            return mapper.toDetails(board, existing);
        }
        List<BoardCell> created = request.cells().stream()
                .map(c -> new BoardCell(board, c.x(), c.y())).toList();
        created.forEach(em::persist);
        em.flush();
        return mapper.toDetails(board, created);
    }

    @Transactional
    public BoardDetailsResponse hideBoard(UUID playerId, String boardId) {
        Board board = ownedForUpdate(playerId, boardId);
        board.hide();
        return details(board);
    }

    @Transactional
    public BoardDetailsResponse republishBoard(UUID playerId, String boardId) {
        Board board = ownedForUpdate(playerId, boardId);
        board.publish();
        return details(board);
    }

    private Board ownedForUpdate(UUID playerId, String boardId) {
        requirePlayer(playerId);
        Board board = boards.findByIdForUpdate(requireBoardId(boardId))
                .orElseThrow(() -> notFound(boardId));
        requireOwner(board, playerId);
        return board;
    }

    private Player requirePlayer(UUID id) {
        if (id == null) throw new InvalidRequestException("Player ID is required");
        return players.findById(id).orElseThrow(() -> new PlayerNotFoundException(id));
    }

    private String requireBoardId(String id) {
        if (id == null || id.isBlank() || id.length() > 64
                || id.codePoints().anyMatch(Character::isISOControl)) {
            throw new InvalidRequestException("Invalid board ID");
        }
        return id;
    }

    private boolean isOwner(Board board, UUID playerId) {
        return playerId != null && board.isCustom() && board.getOwner() != null
                && playerId.equals(board.getOwner().getId());
    }

    private void requireOwner(Board board, UUID playerId) {
        if (!isOwner(board, playerId)) {
            throw new BoardAccessDeniedException("Board is not owned by the player");
        }
    }

    private BoardNotFoundException notFound(String id) {
        return new BoardNotFoundException("Board not found: " + id);
    }

    private List<BoardCell> loadCells(Board board) {
        return cells.findAllById_BoardIdOrderById_XAscId_YAsc(board.getId());
    }

    private BoardDetailsResponse details(Board board) {
        return mapper.toDetails(board, loadCells(board));
    }

    private List<BoardSummaryResponse> summaries(List<Board> list) {
        if (list.isEmpty()) return List.of();
        List<String> ids = list.stream().map(Board::getId).toList();
        Map<String, List<BoardCell>> grouped = cells.findAllById_BoardIdIn(ids).stream()
                .collect(Collectors.groupingBy(c -> c.getId().getBoardId()));
        return list.stream().map(b -> mapper.toSummary(b,
                grouped.getOrDefault(b.getId(), List.of()))).toList();
    }
}
