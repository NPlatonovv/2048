package com.example.game2048.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class GameEngineIntegrationTest {

    private static final int GAME_COUNT = 10;
    private static final int MAX_MOVES = 500;

    static Stream<BoardDefinition> standardBoards() {
        return Stream.of(
            BoardFactory.square(3),
            BoardFactory.square(4),
            BoardFactory.square(5),
            BoardFactory.square(6),
            BoardFactory.hexagonal(1),
            BoardFactory.hexagonal(2),
            BoardFactory.hexagonal(3)
        );
    }

    @ParameterizedTest
    @MethodSource("standardBoards")
    void shouldMaintainGameInvariantsOnStandardBoards(BoardDefinition board) {
        simulateGames(board);
    }

    @Test
    void shouldMaintainGameInvariantsOnCustomSquareBoard() {
        BoardDefinition board = new BoardDefinition(
            GridType.SQUARE,
            Set.of(
                new CellPosition(0, 0),
                new CellPosition(1, 0),
                new CellPosition(2, 0),
                new CellPosition(0, 1),
                new CellPosition(2, 1),
                new CellPosition(0, 2),
                new CellPosition(1, 2),
                new CellPosition(2, 2)
            )
        );

        simulateGames(board);
    }

    @Test
    void shouldMaintainGameInvariantsOnCustomHexagonalBoard() {
        BoardDefinition board = new BoardDefinition(
            GridType.HEXAGONAL,
            Set.of(
                new CellPosition(0, 0),
                new CellPosition(1, 0),
                new CellPosition(2, 0),
                new CellPosition(0, 1),
                new CellPosition(1, 1),
                new CellPosition(0, 2),
                new CellPosition(-1, 2)
            )
        );

        simulateGames(board);
    }

    private void simulateGames(BoardDefinition board) {
        List<Direction> directions = board.getGridType().getDirections();

        MoveProcessor moveProcessor = new MoveProcessor();

        for (int game = 0; game < GAME_COUNT; game++) {
            GameEngine engine = new GameEngine(new TileSpawner(new Random(game)));

            Random directionRandom = new Random(game + 100L);

            GameState initial = engine.startNewGame(board);

            assertEquals(2, initial.getOccupiedCellCount());
            assertEquals(0L, initial.getScore());

            assertValidState(initial, board);

            for (int move = 0; move < MAX_MOVES; move++) {
                GameState before = engine.getState();

                if (before.getStatus() == GameStatus.VICTORY) {
                    assertTrue(engine.keepPlaying());
                    continue;
                }

                if (before.getStatus() == GameStatus.GAME_OVER) {
                    assertFalse(moveProcessor.hasAvailableMoves(before));
                    break;
                }

                assertEquals(GameStatus.ACTIVE, before.getStatus());

                Direction direction = directions.get(directionRandom.nextInt(directions.size()));

                MoveResult expectedMovement = moveProcessor.move(before, direction);

                GameState previousBefore = engine.getPreviousState();

                boolean changed = engine.move(direction);

                GameState after = engine.getState();

                assertEquals(expectedMovement.isChanged(), changed);

                assertValidState(after, board);

                if (changed) {
                    assertSuccessfulMove(before, after, expectedMovement);

                    assertSame(before, engine.getPreviousState());
                } else {
                    assertSame(before, after);

                    assertSame(previousBefore, engine.getPreviousState());
                }

                if (after.getStatus() == GameStatus.ACTIVE) {
                    assertTrue(moveProcessor.hasAvailableMoves(after));
                }

                if (after.getStatus() == GameStatus.GAME_OVER) {
                    assertFalse(moveProcessor.hasAvailableMoves(after));
                }
            }
        }
    }

    private void assertSuccessfulMove(GameState before, GameState after, MoveResult expectedMovement) {
        assertEquals(before.getScore() + expectedMovement.getScoreGained(), after.getScore());

        assertEquals(expectedMovement.getTiles().size() + 1, after.getOccupiedCellCount());

        for (var entry : expectedMovement.getTiles().entrySet()) {
            assertEquals(entry.getValue().longValue(), after.getTileValue(entry.getKey()));
        }

        long valueDifference = sumTileValues(after) - sumTileValues(before);

        assertTrue(valueDifference == 2L || valueDifference == 4L);

        if (before.isVictoryAchieved()) {
            assertTrue(after.isVictoryAchieved());

            assertNotEquals(GameStatus.VICTORY, after.getStatus());
        }
    }

    private void assertValidState(GameState state, BoardDefinition board) {
        assertSame(board, state.getBoard());

        assertTrue(state.getScore() >= 0);

        assertTrue(state.getOccupiedCellCount() <= board.getCellCount());

        assertTrue(board.getCells().containsAll(state.getTiles().keySet()));

        for (long value : state.getTiles().values()) {
            assertTrue(value >= 2);

            assertEquals(0L, value & (value - 1));
        }

        if (state.getMaxTileValue() >= 2048L) {
            assertTrue(state.isVictoryAchieved());
        }

        if (state.getStatus() == GameStatus.VICTORY) {
            assertTrue(state.isVictoryAchieved());
            assertTrue(state.getMaxTileValue() >= 2048L);
        }
    }

    private long sumTileValues(GameState state) {
        long sum = 0L;

        for (long value : state.getTiles().values()) {
            sum = Math.addExact(sum, value);
        }

        return sum;
    }
}
