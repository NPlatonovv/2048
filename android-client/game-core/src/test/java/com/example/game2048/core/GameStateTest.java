package com.example.game2048.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GameStateTest {

    private final BoardDefinition board = BoardFactory.square(4);

    @Test
    void shouldCreateGameState() {
        Map<CellPosition, Long> tiles = Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, 1), 4L);

        GameState state = new GameState(board, tiles, 0L, false, GameStatus.ACTIVE);

        assertEquals(board, state.getBoard());
        assertEquals(tiles, state.getTiles());
        assertEquals(0L, state.getScore());
        assertFalse(state.isVictoryAchieved());
        assertEquals(GameStatus.ACTIVE, state.getStatus());
    }

    @Test
    void shouldReturnTileValue() {
        CellPosition position = new CellPosition(0, 0);

        GameState state = createActiveState(Map.of(position, 8L));

        assertEquals(8L, state.getTileValue(position));
    }

    @Test
    void shouldReturnZeroForEmptyCell() {
        GameState state = createActiveState(Map.of());

        CellPosition position = new CellPosition(0, 0);

        assertEquals(0L, state.getTileValue(position));
        assertTrue(state.isEmpty(position));
    }

    @Test
    void shouldCountOccupiedAndEmptyCells() {
        GameState state = createActiveState(Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, 0), 4L));

        assertEquals(2, state.getOccupiedCellCount());
        assertEquals(14, state.getEmptyCellCount());
        assertFalse(state.isFull());
    }

    @Test
    void shouldDetectFullBoard() {
        Map<CellPosition, Long> tiles = new HashMap<>();

        for (CellPosition position : board.getCells()) {
            tiles.put(position, 2L);
        }

        GameState state = createActiveState(tiles);

        assertTrue(state.isFull());
        assertEquals(0, state.getEmptyCellCount());
        assertEquals(16, state.getOccupiedCellCount());
    }

    @Test
    void shouldReturnMaxTileValue() {
        GameState state = createActiveState(
            Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, 0), 128L, new CellPosition(2, 0), 16L)
        );

        assertEquals(128L, state.getMaxTileValue());
    }

    @Test
    void shouldReturnZeroForEmptyBoard() {
        GameState state = createActiveState(Map.of());

        assertEquals(0L, state.getMaxTileValue());
    }

    @Test
    void shouldRejectTileOutsideBoard() {
        assertThrows(IllegalArgumentException.class, () -> createActiveState(Map.of(new CellPosition(4, 4), 2L)));
    }

    @Test
    void shouldRejectQueryOutsideBoard() {
        GameState state = createActiveState(Map.of());

        assertThrows(IllegalArgumentException.class, () -> state.getTileValue(new CellPosition(4, 4)));
    }

    @ParameterizedTest
    @ValueSource(longs = { -2, 0, 1, 3, 5, 6, 7, 15 })
    void shouldRejectInvalidTileValue(long value) {
        assertThrows(IllegalArgumentException.class, () -> createActiveState(Map.of(new CellPosition(0, 0), value)));
    }

    @ParameterizedTest
    @ValueSource(longs = { 2, 4, 8, 16, 32, 128, 1024 })
    void shouldAcceptValidTileValue(long value) {
        CellPosition position = new CellPosition(0, 0);

        GameState state = createActiveState(Map.of(position, value));

        assertEquals(value, state.getTileValue(position));
    }

    @Test
    void shouldRejectNegativeScore() {
        assertThrows(IllegalArgumentException.class, () ->
            new GameState(board, Map.of(), -1L, false, GameStatus.ACTIVE)
        );
    }

    @Test
    void shouldStoreVictoryState() {
        GameState state = new GameState(board, Map.of(new CellPosition(0, 0), 2048L), 2048L, true, GameStatus.VICTORY);

        assertTrue(state.isVictoryAchieved());
        assertEquals(GameStatus.VICTORY, state.getStatus());
        assertEquals(2048L, state.getMaxTileValue());
    }

    @Test
    void shouldPreserveVictoryAfterContinuing() {
        GameState state = new GameState(board, Map.of(new CellPosition(0, 0), 4096L), 4096L, true, GameStatus.ACTIVE);

        assertTrue(state.isVictoryAchieved());
        assertEquals(GameStatus.ACTIVE, state.getStatus());
    }

    @Test
    void shouldRejectVictoryWithoutAchievement() {
        assertThrows(IllegalArgumentException.class, () ->
            new GameState(board, Map.of(), 0L, false, GameStatus.VICTORY)
        );
    }

    @Test
    void shouldRejectUnrecordedVictory() {
        assertThrows(IllegalArgumentException.class, () -> createActiveState(Map.of(new CellPosition(0, 0), 2048L)));
    }

    @Test
    void shouldRejectFinishedGameWithoutVictory() {
        assertThrows(IllegalArgumentException.class, () ->
            new GameState(board, Map.of(), 0L, false, GameStatus.FINISHED)
        );
    }

    @Test
    void shouldProtectStateFromExternalModification() {
        Map<CellPosition, Long> tiles = new HashMap<>();

        CellPosition position = new CellPosition(0, 0);

        tiles.put(position, 2L);

        GameState state = createActiveState(tiles);

        tiles.put(position, 8L);

        assertEquals(2L, state.getTileValue(position));
    }

    @Test
    void shouldExposeUnmodifiableTiles() {
        GameState state = createActiveState(Map.of(new CellPosition(0, 0), 2L));

        assertThrows(UnsupportedOperationException.class, () -> state.getTiles().clear());
    }

    @Test
    void shouldSupportHexagonalBoard() {
        BoardDefinition hexBoard = BoardFactory.hexagonal(2);

        GameState state = new GameState(
            hexBoard,
            Map.of(new CellPosition(0, 0), 2L, new CellPosition(-1, 1), 4L),
            0L,
            false,
            GameStatus.ACTIVE
        );

        assertEquals(GridType.HEXAGONAL, state.getBoard().getGridType());

        assertEquals(2, state.getOccupiedCellCount());
        assertEquals(17, state.getEmptyCellCount());
    }

    private GameState createActiveState(Map<CellPosition, Long> tiles) {
        return new GameState(board, tiles, 0L, false, GameStatus.ACTIVE);
    }
}
