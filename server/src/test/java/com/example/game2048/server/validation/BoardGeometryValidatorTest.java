package com.example.game2048.server.validation;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.example.game2048.server.dto.request.CellRequest;
import com.example.game2048.server.entity.GridType;

import static org.junit.jupiter.api.Assertions.*;

class BoardGeometryValidatorTest {

    private final BoardGeometryValidator validator =
            new BoardGeometryValidator();

    @Test
    void shouldAcceptSquareBoard() {

        assertDoesNotThrow(
                () -> validator.validate(
                        GridType.SQUARE,
                        createSquare(3)
                )
        );
    }

    @Test
    void shouldAcceptHexagonalBoard() {

        assertDoesNotThrow(
                () -> validator.validate(
                        GridType.HEXAGONAL,
                        createHexagon(2)
                )
        );
    }

    @Test
    void shouldAcceptSquareBoardWithHole() {

        List<CellRequest> cells =
                new ArrayList<>(createSquare(3));

        cells.remove(new CellRequest(1, 1));

        assertDoesNotThrow(
                () -> validator.validate(
                        GridType.SQUARE,
                        cells
                )
        );
    }

    @Test
    void shouldAcceptHexagonalBoardWithHole() {

        List<CellRequest> cells =
                new ArrayList<>(createHexagon(2));

        cells.remove(new CellRequest(0, 0));

        assertDoesNotThrow(
                () -> validator.validate(
                        GridType.HEXAGONAL,
                        cells
                )
        );
    }

    @ParameterizedTest
    @EnumSource(GridType.class)
    void shouldAcceptMinimumCellCount(
            GridType gridType
    ) {

        assertDoesNotThrow(
                () -> validator.validate(
                        gridType,
                        gridType == GridType.SQUARE ? createLine(7) : createHexagon(1)
                )
        );
    }

    @ParameterizedTest
    @EnumSource(GridType.class)
    void shouldAcceptMaximumCellCount(
            GridType gridType
    ) {

        assertDoesNotThrow(
                () -> validator.validate(
                        gridType,
                        gridType == GridType.SQUARE ? createSquare(9) : createHexagon(4)
                )
        );
    }

    @Test
    void shouldAcceptMaximumHexagonalBoard() {

        List<CellRequest> cells = createHexagon(4);

        assertEquals(61, cells.size());

        assertDoesNotThrow(
                () -> validator.validate(
                        GridType.HEXAGONAL,
                        cells
                )
        );
    }

    @Test
    void shouldRejectTooFewCells() {

        assertRejected(
                GridType.SQUARE,
                createLine(6)
        );
    }

    @Test
    void shouldRejectTooManyCells() {

        List<CellRequest> cells = createSquare(9);
        cells.add(new CellRequest(9, 0));
        assertRejected(GridType.SQUARE, cells);
    }

    @ParameterizedTest
    @EnumSource(GridType.class)
    void shouldRejectDuplicateCells(
            GridType gridType
    ) {

        List<CellRequest> cells =
                new ArrayList<>(gridType == GridType.SQUARE ? createLine(7) : createHexagon(1));

        cells.add(new CellRequest(0, 0));

        assertRejected(gridType, cells);
    }

    @ParameterizedTest
    @EnumSource(GridType.class)
    void shouldRejectDisconnectedBoard(
            GridType gridType
    ) {

        List<CellRequest> cells =
                new ArrayList<>(gridType == GridType.SQUARE ? createLine(7) : createHexagon(1));

        cells.add(gridType == GridType.SQUARE ? new CellRequest(8, 8) : new CellRequest(4, 0));

        assertRejected(gridType, cells);
    }

    @Test
    void shouldRejectDiagonalSquareConnections() {

        List<CellRequest> cells = new ArrayList<>();

        for (int i = 0; i < 7; i++) {

            cells.add(
                    new CellRequest(i, i)
            );
        }

        assertRejected(
                GridType.SQUARE,
                cells
        );
    }

    @Test
    void shouldAcceptAxialHexagonalConnections() {

        List<CellRequest> cells = new ArrayList<>();

        for (int i = 0; i < 7; i++) {

            cells.add(
                    new CellRequest(i - 3, 3 - i)
            );
        }

        assertDoesNotThrow(
                () -> validator.validate(
                        GridType.HEXAGONAL,
                        cells
                )
        );
    }

    @Test
    void shouldRejectInvalidHexagonalConnections() {

        List<CellRequest> cells = new ArrayList<>();

        cells.addAll(List.of(new CellRequest(-2, -2), new CellRequest(-1, -1),
                new CellRequest(0, 0), new CellRequest(1, 1), new CellRequest(2, 2),
                new CellRequest(-2, -1), new CellRequest(-1, -2)));

        assertRejected(
                GridType.HEXAGONAL,
                cells
        );
    }

    @Test
    void shouldRejectNullGridType() {

        assertRejected(
                null,
                createLine(7)
        );
    }

    @Test
    void shouldRejectNullCellList() {

        assertRejected(
                GridType.SQUARE,
                null
        );
    }

    @Test
    void shouldRejectNullCell() {

        List<CellRequest> cells =
                new ArrayList<>(createLine(7));

        cells.add(null);

        assertRejected(
                GridType.SQUARE,
                cells
        );
    }

    @Test
    void shouldRejectMissingCellCoordinate() {

        List<CellRequest> cells =
                new ArrayList<>(createLine(7));

        cells.add(new CellRequest(null, 0));

        assertRejected(
                GridType.SQUARE,
                cells
        );
    }

    @Test
    void shouldRejectExtremeCoordinates() {

        List<CellRequest> cells =
                new ArrayList<>(createLine(7));

        cells.add(
                new CellRequest(
                        Integer.MAX_VALUE,
                        Integer.MIN_VALUE
                )
        );

        assertRejected(
                GridType.SQUARE,
                cells
        );
    }

    @Test
    void shouldAcceptTranslatedConnectedBoard() {

        List<CellRequest> cells = createSquare(3)
                .stream()
                .map(cell ->
                        new CellRequest(
                                cell.x() + 6,
                                cell.y() + 6
                        )
                )
                .toList();

        assertDoesNotThrow(
                () -> validator.validate(
                        GridType.SQUARE,
                        cells
                )
        );
    }

    @Test
    void shouldRejectTooManyHexagonalCells() {
        List<CellRequest> cells = createHexagon(4);
        cells.add(new CellRequest(0, 0));
        assertRejected(GridType.HEXAGONAL, cells);
    }

    @Test
    void shouldRejectPositionsOutsideEditor() {
        for (CellRequest position : List.of(new CellRequest(-1, 0), new CellRequest(9, 0))) {
            List<CellRequest> cells = createSquare(3);
            cells.add(position);
            assertRejected(GridType.SQUARE, cells);
        }
        for (CellRequest position : List.of(new CellRequest(5, 0), new CellRequest(-5, 0),
                new CellRequest(4, 4), new CellRequest(-4, -4))) {
            List<CellRequest> cells = createHexagon(1);
            cells.add(position);
            assertRejected(GridType.HEXAGONAL, cells);
        }
    }

    private void assertRejected(
            GridType gridType,
            List<CellRequest> cells
    ) {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate(
                        gridType,
                        cells
                )
        );
    }

    private List<CellRequest> createSquare(int size) {

        List<CellRequest> cells = new ArrayList<>();

        for (int x = 0; x < size; x++) {

            for (int y = 0; y < size; y++) {

                cells.add(
                        new CellRequest(x, y)
                );
            }
        }

        return cells;
    }

    private List<CellRequest> createHexagon(int radius) {

        List<CellRequest> cells = new ArrayList<>();

        for (int x = -radius; x <= radius; x++) {

            for (int y = -radius; y <= radius; y++) {

                if (Math.abs(x + y) <= radius) {

                    cells.add(
                            new CellRequest(x, y)
                    );
                }
            }
        }

        return cells;
    }

    private List<CellRequest> createLine(int size) {

        List<CellRequest> cells = new ArrayList<>();

        for (int x = 0; x < size; x++) {

            cells.add(
                    new CellRequest(x, 0)
            );
        }

        return cells;
    }
}