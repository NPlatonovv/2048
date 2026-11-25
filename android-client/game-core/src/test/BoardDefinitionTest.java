package com.example.game2048.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BoardDefinitionTest {

    @ParameterizedTest
    @CsvSource({
            "3, 9",
            "4, 16",
            "5, 25",
            "6, 36"
    })
    void shouldCreateSquareBoard(
            int size,
            int expectedCellCount
    ) {
        BoardDefinition board = BoardFactory.square(size);

        assertEquals(GridType.SQUARE, board.getGridType());
        assertEquals(expectedCellCount, board.getCellCount());
    }

    @ParameterizedTest
    @CsvSource({
            "1, 7",
            "2, 19",
            "3, 37"
    })
    void shouldCreateHexagonalBoard(
            int radius,
            int expectedCellCount
    ) {
        BoardDefinition board = BoardFactory.hexagonal(radius);

        assertEquals(GridType.HEXAGONAL, board.getGridType());
        assertEquals(expectedCellCount, board.getCellCount());
        assertTrue(board.contains(new CellPosition(0, 0)));
    }

    @Test
    void shouldMoveToNeighboringCell() {
        CellPosition position = new CellPosition(1, 1);

        assertEquals(
                new CellPosition(2, 1),
                position.move(Direction.RIGHT)
        );

        assertEquals(
                new CellPosition(1, 0),
                position.move(Direction.UP)
        );
    }

    @Test
    void shouldSupportCorrectDirections() {
        assertEquals(4, GridType.SQUARE.getDirectionCount());
        assertEquals(6, GridType.HEXAGONAL.getDirectionCount());

        assertTrue(GridType.SQUARE.supports(Direction.UP));

        assertFalse(
                GridType.SQUARE.supports(Direction.UPPER_LEFT)
        );

        assertFalse(
                GridType.HEXAGONAL.supports(Direction.UP)
        );
    }

    @Test
    void shouldCreateConnectedCustomBoard() {
        Set<CellPosition> cells = Set.of(
                new CellPosition(0, 0),
                new CellPosition(1, 0),
                new CellPosition(1, 1),
                new CellPosition(2, 1)
        );

        BoardDefinition board =
                new BoardDefinition(GridType.SQUARE, cells);

        assertEquals(4, board.getCellCount());

        assertFalse(board.contains(new CellPosition(0, 1)));
    }

    @Test
    void shouldAllowInternalHole() {
        Set<CellPosition> cells = new HashSet<>();

        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                if (x != 1 || y != 1) {
                    cells.add(new CellPosition(x, y));
                }
            }
        }

        BoardDefinition board =
                new BoardDefinition(GridType.SQUARE, cells);

        assertEquals(8, board.getCellCount());

        assertFalse(board.contains(new CellPosition(1, 1)));
    }

    @Test
    void shouldRejectDisconnectedBoard() {
        Set<CellPosition> cells = Set.of(
                new CellPosition(0, 0),
                new CellPosition(1, 0),
                new CellPosition(5, 5)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new BoardDefinition(GridType.SQUARE, cells)
        );
    }

    @Test
    void shouldRejectDiagonalOnlySquareConnection() {
        Set<CellPosition> cells = Set.of(
                new CellPosition(0, 0),
                new CellPosition(1, 1)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new BoardDefinition(GridType.SQUARE, cells)
        );
    }

    @Test
    void shouldRejectBoardWithOneCell() {
        Set<CellPosition> cells = Set.of(
                new CellPosition(0, 0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new BoardDefinition(GridType.SQUARE, cells)
        );
    }

    @Test
    void shouldRejectInvalidStandardSizes() {
        assertThrows(
                IllegalArgumentException.class,
                () -> BoardFactory.square(2)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> BoardFactory.square(7)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> BoardFactory.hexagonal(0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> BoardFactory.hexagonal(4)
        );
    }

    @Test
    void shouldProtectBoardFromModification() {
        Set<CellPosition> cells = new HashSet<>();

        cells.add(new CellPosition(0, 0));
        cells.add(new CellPosition(1, 0));

        BoardDefinition board =
                new BoardDefinition(GridType.SQUARE, cells);

        cells.clear();

        assertEquals(2, board.getCellCount());

        assertThrows(
                UnsupportedOperationException.class,
                () -> board.getCells().clear()
        );
    }
}
