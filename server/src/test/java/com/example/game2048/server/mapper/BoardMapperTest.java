package com.example.game2048.server.mapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.example.game2048.server.dto.response.BoardDetailsResponse;
import com.example.game2048.server.dto.response.BoardSummaryResponse;
import com.example.game2048.server.dto.response.CellResponse;
import com.example.game2048.server.entity.Board;
import com.example.game2048.server.entity.BoardCell;
import com.example.game2048.server.entity.BoardStatus;
import com.example.game2048.server.entity.BoardType;
import com.example.game2048.server.entity.GridType;
import com.example.game2048.server.entity.Player;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BoardMapperTest {

    private final BoardMapper mapper =
            new BoardMapper();

    @Test
    void shouldMapCustomBoardSummary() {

        Player owner = createOwner();

        Board board = new Board(
                UUID.randomUUID().toString(),
                owner,
                "Custom Board",
                GridType.SQUARE
        );

        BoardSummaryResponse response =
                mapper.toSummary(
                        board,
                        createCells(board)
                );

        assertEquals(
                board.getId(),
                response.id()
        );

        assertEquals(
                "Custom Board",
                response.name()
        );

        assertEquals(
                GridType.SQUARE,
                response.gridType()
        );

        assertEquals(
                BoardType.CUSTOM,
                response.boardType()
        );

        assertEquals(
                BoardStatus.PUBLISHED,
                response.status()
        );

        assertEquals(
                owner.getId(),
                response.ownerId()
        );

        assertEquals(
                "TestPlayer",
                response.ownerNickname()
        );

        assertEquals(9, response.cellCount());
        assertEquals(9, response.cells().size());
    }

    @Test
    void shouldMapBoardDetails() {

        Board board = new Board(
                UUID.randomUUID().toString(),
                createOwner(),
                "Custom Board",
                GridType.SQUARE
        );

        BoardDetailsResponse response =
                mapper.toDetails(
                        board,
                        createCells(board)
                );

        assertEquals(
                board.getId(),
                response.id()
        );

        assertEquals(
                board.getCreatedAt(),
                response.createdAt()
        );

        assertEquals(
                board.getUpdatedAt(),
                response.updatedAt()
        );

        assertEquals(
                9,
                response.cellCount()
        );
    }

    @Test
    void shouldMapStandardBoardWithoutOwner() {

        Board board = createStandardBoard();

        BoardDetailsResponse response =
                mapper.toDetails(
                        board,
                        createCells(board)
                );

        assertEquals(
                BoardType.STANDARD,
                response.boardType()
        );

        assertEquals(
                "square-3",
                response.id()
        );

        assertNull(response.ownerId());
        assertNull(response.ownerNickname());
    }

    @Test
    void shouldMapHiddenBoardStatus() {

        Board board = new Board(
                UUID.randomUUID().toString(),
                createOwner(),
                "Hidden Board",
                GridType.SQUARE
        );

        board.hide();

        BoardSummaryResponse response =
                mapper.toSummary(
                        board,
                        createCells(board)
                );

        assertEquals(
                BoardStatus.HIDDEN,
                response.status()
        );
    }

    @Test
    void shouldSortCellsByCoordinates() {

        Board board = createStandardBoard();

        List<BoardCell> cells = List.of(
                new BoardCell(board, 2, 1),
                new BoardCell(board, 0, 1),
                new BoardCell(board, 1, 0),
                new BoardCell(board, 0, 0)
        );

        BoardSummaryResponse response =
                mapper.toSummary(board, cells);

        assertEquals(
                List.of(
                        new CellResponse(0, 0),
                        new CellResponse(0, 1),
                        new CellResponse(1, 0),
                        new CellResponse(2, 1)
                ),
                response.cells()
        );
    }

    @Test
    void shouldRejectCellsFromAnotherBoard() {

        Board board = createStandardBoard();

        Board another = new Board(
                UUID.randomUUID().toString(),
                createOwner(),
                "Another Board",
                GridType.SQUARE
        );

        List<BoardCell> cells = List.of(
                new BoardCell(another, 0, 0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.toSummary(
                        board,
                        cells
                )
        );
    }

    @Test
    void shouldReturnImmutableCellList() {

        Board board = createStandardBoard();

        BoardSummaryResponse response =
                mapper.toSummary(
                        board,
                        createCells(board)
                );

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.cells().add(
                        new CellResponse(10, 10)
                )
        );
    }

    @Test
    void shouldNotChangeResponseWhenSourceListChanges() {

        Board board = createStandardBoard();

        List<BoardCell> cells =
                createCells(board);

        BoardDetailsResponse response =
                mapper.toDetails(board, cells);

        cells.clear();

        assertEquals(
                9,
                response.cells().size()
        );

        assertEquals(
                9,
                response.cellCount()
        );
    }

    private Player createOwner() {

        Player owner = mock(Player.class);

        when(owner.getId())
                .thenReturn(UUID.randomUUID());

        when(owner.getNickname())
                .thenReturn("TestPlayer");

        return owner;
    }

    private Board createStandardBoard() {

        Board board = mock(Board.class);

        Instant time = Instant.parse(
                "2026-01-01T12:00:00Z"
        );

        when(board.getId())
                .thenReturn("square-3");

        when(board.getName())
                .thenReturn("3 × 3");

        when(board.getGridType())
                .thenReturn(GridType.SQUARE);

        when(board.getBoardType())
                .thenReturn(BoardType.STANDARD);

        when(board.getStatus())
                .thenReturn(BoardStatus.PUBLISHED);

        when(board.getCreatedAt())
                .thenReturn(time);

        when(board.getUpdatedAt())
                .thenReturn(time);

        return board;
    }

    private List<BoardCell> createCells(Board board) {

        List<BoardCell> cells =
                new ArrayList<>();

        for (int x = 0; x < 3; x++) {

            for (int y = 0; y < 3; y++) {

                cells.add(
                        new BoardCell(board, x, y)
                );
            }
        }

        return cells;
    }
}