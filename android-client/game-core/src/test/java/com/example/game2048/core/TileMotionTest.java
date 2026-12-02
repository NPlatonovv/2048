package com.example.game2048.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class TileMotionTest {

    private final MoveProcessor processor = new MoveProcessor();

    @Test
    void shouldReturnMotionForMovedTile() {
        GameState state = createState(Map.of(new CellPosition(3, 0), 8L));

        MoveResult result = processor.move(state, Direction.LEFT);

        assertEquals(1, result.getMotions().size());

        assertTrue(result.getMotions().contains(new TileMotion(new CellPosition(3, 0), new CellPosition(0, 0), 8L)));
    }

    @Test
    void shouldReturnTwoMotionsForMergedTiles() {
        GameState state = createState(Map.of(new CellPosition(0, 0), 2L, new CellPosition(2, 0), 2L));

        MoveResult result = processor.move(state, Direction.LEFT);

        CellPosition target = new CellPosition(0, 0);

        assertEquals(2, result.getMotions().size());

        assertTrue(result.getMotions().contains(new TileMotion(new CellPosition(0, 0), target, 2L)));

        assertTrue(result.getMotions().contains(new TileMotion(new CellPosition(2, 0), target, 2L)));

        assertEquals(4L, result.getScoreGained());
    }

    @Test
    void shouldIncludeStationaryTiles() {
        GameState state = createState(Map.of(new CellPosition(0, 0), 8L, new CellPosition(3, 1), 4L));

        MoveResult result = processor.move(state, Direction.LEFT);

        assertEquals(2, result.getMotions().size());

        assertTrue(result.getMotions().contains(new TileMotion(new CellPosition(0, 0), new CellPosition(0, 0), 8L)));
    }

    @Test
    void shouldReturnEmptyMotionsForUnsuccessfulMove() {
        GameState state = createState(Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, 0), 4L));

        MoveResult result = processor.move(state, Direction.LEFT);

        assertFalse(result.isChanged());
        assertTrue(result.getMotions().isEmpty());
    }

    @Test
    void shouldReturnHexagonalMotion() {
        GameState state = new GameState(
            BoardFactory.hexagonal(1),
            Map.of(new CellPosition(0, 0), 8L),
            0L,
            false,
            GameStatus.ACTIVE
        );

        MoveResult result = processor.move(state, Direction.UPPER_RIGHT);

        assertTrue(result.getMotions().contains(new TileMotion(new CellPosition(0, 0), new CellPosition(1, -1), 8L)));
    }

    @Test
    void shouldReturnImmutableMotionList() {
        GameState state = createState(Map.of(new CellPosition(3, 0), 2L));

        MoveResult result = processor.move(state, Direction.LEFT);

        assertThrows(UnsupportedOperationException.class, () -> result.getMotions().clear());
    }

    @Test
    void shouldStoreLastSuccessfulMoveResult() {
        GameEngine engine = new GameEngine();

        GameState state = createState(Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, 0), 2L));

        engine.restoreGame(state, null);

        assertNull(engine.getLastMoveResult());

        assertTrue(engine.move(Direction.LEFT));

        MoveResult result = engine.getLastMoveResult();

        assertNotNull(result);
        assertEquals(2, result.getMotions().size());

        assertTrue(engine.undo());

        assertNull(engine.getLastMoveResult());
    }

    private GameState createState(Map<CellPosition, Long> tiles) {
        return new GameState(BoardFactory.square(4), tiles, 0L, false, GameStatus.ACTIVE);
    }
}
