package com.example.game2048.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GameFactoryTest {

    private final GameFactory gameFactory = new GameFactory(new TileSpawner(new Random(42)));

    @ParameterizedTest
    @ValueSource(ints = { 3, 4, 5, 6 })
    void shouldCreateSquareGame(int size) {
        BoardDefinition board = BoardFactory.square(size);

        GameState state = gameFactory.createGame(board);

        assertInitialState(state, board);
    }

    @ParameterizedTest
    @ValueSource(ints = { 1, 2, 3 })
    void shouldCreateHexagonalGame(int radius) {
        BoardDefinition board = BoardFactory.hexagonal(radius);

        GameState state = gameFactory.createGame(board);

        assertInitialState(state, board);
    }

    @Test
    void shouldCreateCustomBoardGame() {
        BoardDefinition board = new BoardDefinition(
            GridType.SQUARE,
            Set.of(new CellPosition(0, 0), new CellPosition(1, 0), new CellPosition(1, 1), new CellPosition(2, 1))
        );

        GameState state = gameFactory.createGame(board);

        assertInitialState(state, board);
    }

    @Test
    void shouldDetectGameOverOnTwoCellBoard() {
        BoardDefinition board = new BoardDefinition(
            GridType.SQUARE,
            Set.of(new CellPosition(0, 0), new CellPosition(1, 0))
        );

        TileSpawner controlledSpawner = new TileSpawner(
            new Random() {
                private int index = 0;

                private final int[] values = { 0, 0, 0, 9 };

                @Override
                public int nextInt(int bound) {
                    int value = values[index++];

                    assertTrue(value >= 0 && value < bound);

                    return value;
                }
            }
        );

        GameFactory factory = new GameFactory(controlledSpawner);

        GameState state = factory.createGame(board);

        assertEquals(2, state.getOccupiedCellCount());
        assertEquals(0L, state.getScore());

        assertEquals(GameStatus.GAME_OVER, state.getStatus());
    }

    private void assertInitialState(GameState state, BoardDefinition board) {
        assertEquals(board, state.getBoard());

        assertEquals(2, state.getOccupiedCellCount());

        assertEquals(board.getCellCount() - 2, state.getEmptyCellCount());

        assertEquals(0L, state.getScore());
        assertFalse(state.isVictoryAchieved());
        assertEquals(GameStatus.ACTIVE, state.getStatus());

        for (long value : state.getTiles().values()) {
            assertTrue(value == 2L || value == 4L);
        }

        assertTrue(board.getCells().containsAll(state.getTiles().keySet()));
    }
}
