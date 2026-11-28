package com.example.game2048.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class MoveProcessorTest {

    private final BoardDefinition board = BoardFactory.square(4);

    private final MoveProcessor processor = new MoveProcessor();

    @ParameterizedTest
    @CsvSource({
        "'0 2 0 4', '2 4 0 0', 0",
        "'2 2 0 0', '4 0 0 0', 4",
        "'2 2 4 0', '4 4 0 0', 4",
        "'2 2 2 2', '4 4 0 0', 8",
        "'4 4 8 8', '8 16 0 0', 24",
        "'2 2 4 4', '4 8 0 0', 12",
        "'2 0 2 2', '4 2 0 0', 4",
        "'2 4 8 16', '2 4 8 16', 0",
        "'0 0 0 0', '0 0 0 0', 0"
    })
    void shouldProcessRowMovingLeft(String initialRow, String expectedRow, long expectedScore) {
        GameState state = createState(board, createRow(initialRow));

        MoveResult result = processor.move(state, Direction.LEFT);

        Map<CellPosition, Long> expected = createRow(expectedRow);

        assertEquals(expected, result.getTiles());
        assertEquals(expectedScore, result.getScoreGained());

        assertEquals(!expected.equals(state.getTiles()), result.isChanged());
    }

    @Test
    void shouldMergeInCorrectOrderMovingRight() {
        GameState state = createState(board, createRow("2 2 2 0"));

        MoveResult result = processor.move(state, Direction.RIGHT);

        assertEquals(createRow("0 0 2 4"), result.getTiles());

        assertEquals(4L, result.getScoreGained());
    }

    @ParameterizedTest
    @EnumSource(value = Direction.class, names = { "UP", "DOWN", "LEFT", "RIGHT" })
    void shouldSupportAllSquareDirections(Direction direction) {
        BoardDefinition smallBoard = BoardFactory.square(3);

        CellPosition center = new CellPosition(1, 1);
        CellPosition target = center.move(direction);

        GameState state = createState(smallBoard, Map.of(center, 2L, target, 2L));

        MoveResult result = processor.move(state, direction);

        assertEquals(Map.of(target, 4L), result.getTiles());

        assertEquals(4L, result.getScoreGained());
        assertTrue(result.isChanged());
    }

    @ParameterizedTest
    @EnumSource(
        value = Direction.class,
        names = { "LEFT", "RIGHT", "UPPER_LEFT", "UPPER_RIGHT", "LOWER_LEFT", "LOWER_RIGHT" }
    )
    void shouldSupportAllHexagonalDirections(Direction direction) {
        BoardDefinition hexBoard = BoardFactory.hexagonal(1);

        CellPosition center = new CellPosition(0, 0);
        CellPosition target = center.move(direction);

        GameState state = createState(hexBoard, Map.of(center, 2L, target, 2L));

        MoveResult result = processor.move(state, direction);

        assertEquals(Map.of(target, 4L), result.getTiles());

        assertEquals(4L, result.getScoreGained());
        assertTrue(result.isChanged());
    }

    @Test
    void shouldNotMoveTilesThroughMissingCells() {
        BoardDefinition customBoard = new BoardDefinition(
            GridType.SQUARE,
            Set.of(
                new CellPosition(0, 0),
                new CellPosition(1, 0),
                new CellPosition(3, 0),
                new CellPosition(4, 0),
                new CellPosition(0, 1),
                new CellPosition(1, 1),
                new CellPosition(2, 1),
                new CellPosition(3, 1),
                new CellPosition(4, 1)
            )
        );

        GameState state = createState(customBoard, Map.of(new CellPosition(1, 0), 2L, new CellPosition(4, 0), 2L));

        MoveResult result = processor.move(state, Direction.LEFT);

        assertEquals(Map.of(new CellPosition(0, 0), 2L, new CellPosition(3, 0), 2L), result.getTiles());

        assertEquals(0L, result.getScoreGained());
        assertTrue(result.isChanged());
    }

    @Test
    void shouldRespectMissingHexagonalCells() {
        BoardDefinition customBoard = new BoardDefinition(
            GridType.HEXAGONAL,
            Set.of(new CellPosition(-1, 0), new CellPosition(1, 0), new CellPosition(-1, 1), new CellPosition(0, 1))
        );

        Map<CellPosition, Long> tiles = Map.of(new CellPosition(-1, 0), 2L, new CellPosition(1, 0), 2L);

        GameState state = createState(customBoard, tiles);

        MoveResult result = processor.move(state, Direction.LEFT);

        assertEquals(tiles, result.getTiles());
        assertEquals(0L, result.getScoreGained());
        assertFalse(result.isChanged());
    }

    @Test
    void shouldAccumulateScoreFromMultipleLines() {
        GameState state = createState(
            board,
            Map.of(
                new CellPosition(0, 0),
                2L,
                new CellPosition(1, 0),
                2L,
                new CellPosition(0, 1),
                4L,
                new CellPosition(1, 1),
                4L
            )
        );

        MoveResult result = processor.move(state, Direction.LEFT);

        assertEquals(12L, result.getScoreGained());

        assertEquals(Map.of(new CellPosition(0, 0), 4L, new CellPosition(0, 1), 8L), result.getTiles());
    }

    @Test
    void shouldPreserveOriginalState() {
        Map<CellPosition, Long> initial = createRow("2 2 4 0");

        GameState state = createState(board, initial);

        processor.move(state, Direction.LEFT);

        assertEquals(initial, state.getTiles());
        assertEquals(0L, state.getScore());
        assertEquals(GameStatus.ACTIVE, state.getStatus());
    }

    @Test
    void shouldReturnUnmodifiableResult() {
        GameState state = createState(board, createRow("2 2 0 0"));

        MoveResult result = processor.move(state, Direction.LEFT);

        assertThrows(UnsupportedOperationException.class, () -> result.getTiles().clear());
    }

    @Test
    void shouldRejectUnsupportedSquareDirection() {
        GameState state = createState(board, Map.of());

        assertThrows(IllegalArgumentException.class, () -> processor.move(state, Direction.UPPER_LEFT));
    }

    @Test
    void shouldRejectUnsupportedHexagonalDirection() {
        GameState state = createState(BoardFactory.hexagonal(1), Map.of());

        assertThrows(IllegalArgumentException.class, () -> processor.move(state, Direction.UP));
    }

    @Test
    void shouldDetectAvailableMoveWithEmptyCell() {
        GameState state = createState(board, Map.of(new CellPosition(0, 0), 2L));

        assertTrue(processor.hasAvailableMoves(state));
    }

    @Test
    void shouldDetectAvailableMergeOnFullBoard() {
        Map<CellPosition, Long> tiles = createCheckerboard();

        tiles.put(new CellPosition(1, 0), 2L);

        GameState state = createState(board, tiles);

        assertTrue(state.isFull());
        assertTrue(processor.hasAvailableMoves(state));
    }

    @Test
    void shouldDetectNoAvailableMoves() {
        GameState state = createState(board, createCheckerboard());

        assertTrue(state.isFull());
        assertFalse(processor.hasAvailableMoves(state));
    }

    @Test
    void shouldDetectNoMovesOnEmptyBoard() {
        GameState state = createState(board, Map.of());

        assertFalse(processor.hasAvailableMoves(state));
    }

    @Test
    void shouldDetectNoMovesOnFullHexagonalBoard() {
        BoardDefinition hexBoard = BoardFactory.hexagonal(1);

        Map<CellPosition, Long> tiles = new HashMap<>();

        for (CellPosition position : hexBoard.getCells()) {
            int color = Math.floorMod(position.x() - position.y(), 3);

            tiles.put(position, 2L << color);
        }

        GameState state = createState(hexBoard, tiles);

        assertTrue(state.isFull());
        assertFalse(processor.hasAvailableMoves(state));
    }

    @Test
    void shouldMergeInto2048() {
        GameState state = createState(board, createRow("1024 1024 0 0"));

        MoveResult result = processor.move(state, Direction.LEFT);

        assertEquals(Map.of(new CellPosition(0, 0), 2048L), result.getTiles());

        assertEquals(2048L, result.getScoreGained());
        assertTrue(result.isChanged());
    }

    @Test
    void shouldDetectTileValueOverflow() {
        long value = 1L << 62;

        GameState state = new GameState(
            board,
            Map.of(new CellPosition(0, 0), value, new CellPosition(1, 0), value),
            0L,
            true,
            GameStatus.ACTIVE
        );

        assertThrows(ArithmeticException.class, () -> processor.move(state, Direction.LEFT));
    }

    private GameState createState(BoardDefinition board, Map<CellPosition, Long> tiles) {
        return new GameState(board, tiles, 0L, false, GameStatus.ACTIVE);
    }

    private Map<CellPosition, Long> createRow(String row) {
        Map<CellPosition, Long> tiles = new HashMap<>();

        String[] values = row.split(" ");

        for (int x = 0; x < values.length; x++) {
            long value = Long.parseLong(values[x]);

            if (value != 0L) {
                tiles.put(new CellPosition(x, 0), value);
            }
        }

        return tiles;
    }

    private Map<CellPosition, Long> createCheckerboard() {
        Map<CellPosition, Long> tiles = new HashMap<>();

        for (CellPosition position : board.getCells()) {
            long value = (position.x() + position.y()) % 2 == 0 ? 2L : 4L;

            tiles.put(position, value);
        }

        return tiles;
    }
}
