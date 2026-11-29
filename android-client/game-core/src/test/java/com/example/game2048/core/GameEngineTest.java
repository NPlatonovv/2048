package com.example.game2048.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GameEngineTest {

    private final BoardDefinition board = BoardFactory.square(4);

    private final GameEngine engine = new GameEngine(new TileSpawner(new Random(42)));

    @Test
    void shouldStartNewGame() {
        GameState state = engine.startNewGame(board);

        assertTrue(engine.hasGame());
        assertSame(state, engine.getState());

        assertEquals(2, state.getOccupiedCellCount());
        assertEquals(0L, state.getScore());

        assertEquals(GameStatus.ACTIVE, state.getStatus());

        assertFalse(state.isVictoryAchieved());
        assertFalse(engine.canUndo());
        assertNull(engine.getPreviousState());
    }

    @Test
    void shouldNotHaveGameBeforeInitialization() {
        assertFalse(engine.hasGame());
        assertFalse(engine.canUndo());
        assertFalse(engine.undo());

        assertThrows(IllegalStateException.class, engine::getState);
    }

    @Test
    void shouldPerformSuccessfulMove() {
        GameState initial = createState(Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, 0), 2L), 100L, false);

        engine.restoreGame(initial, null);

        assertTrue(engine.move(Direction.LEFT));

        GameState result = engine.getState();

        assertEquals(104L, result.getScore());

        assertEquals(4L, result.getTileValue(new CellPosition(0, 0)));

        assertEquals(2, result.getOccupiedCellCount());

        assertTrue(engine.canUndo());
        assertSame(initial, engine.getPreviousState());
    }

    @Test
    void shouldMoveWithoutIncreasingScore() {
        GameState initial = createState(Map.of(new CellPosition(3, 0), 8L), 100L, false);

        engine.restoreGame(initial, null);

        assertTrue(engine.move(Direction.LEFT));

        GameState result = engine.getState();

        assertEquals(100L, result.getScore());

        assertEquals(8L, result.getTileValue(new CellPosition(0, 0)));

        assertEquals(2, result.getOccupiedCellCount());
    }

    @Test
    void shouldNotChangeStateAfterUnsuccessfulMove() {
        GameState initial = createState(Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, 0), 4L), 100L, false);

        GameEngine controlledEngine = new GameEngine(
            new TileSpawner(
                new Random() {
                    @Override
                    public int nextInt(int bound) {
                        throw new AssertionError("Random must not be called");
                    }
                }
            )
        );

        controlledEngine.restoreGame(initial, null);

        assertFalse(controlledEngine.move(Direction.LEFT));

        assertSame(initial, controlledEngine.getState());

        assertNull(controlledEngine.getPreviousState());

        assertFalse(controlledEngine.canUndo());
    }

    @Test
    void shouldPreserveUndoAfterUnsuccessfulMove() {
        GameState previous = createState(Map.of(new CellPosition(1, 0), 2L), 0L, false);

        GameState current = createState(Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, 0), 4L), 0L, false);

        engine.restoreGame(current, previous);

        assertFalse(engine.move(Direction.LEFT));

        assertSame(current, engine.getState());

        assertSame(previous, engine.getPreviousState());

        assertTrue(engine.canUndo());
    }

    @Test
    void shouldRestoreStateAfterUndo() {
        GameState initial = createState(Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, 0), 2L), 100L, false);

        engine.restoreGame(initial, null);

        assertTrue(engine.move(Direction.LEFT));

        assertTrue(engine.undo());

        assertSame(initial, engine.getState());

        assertEquals(100L, engine.getState().getScore());

        assertFalse(engine.canUndo());

        assertNull(engine.getPreviousState());

        assertFalse(engine.undo());
    }

    @Test
    void shouldUndoOnlyLastSuccessfulMove() {
        GameEngine controlledEngine = new GameEngine(createControlledSpawner());

        GameState initial = createState(Map.of(new CellPosition(3, 0), 8L), 0L, false);

        controlledEngine.restoreGame(initial, null);

        assertTrue(controlledEngine.move(Direction.LEFT));

        GameState afterFirstMove = controlledEngine.getState();

        assertTrue(controlledEngine.move(Direction.RIGHT));

        assertTrue(controlledEngine.undo());

        assertSame(afterFirstMove, controlledEngine.getState());

        assertFalse(controlledEngine.undo());
    }

    @Test
    void shouldClearUndoWhenStartingNewGame() {
        GameState initial = createState(Map.of(new CellPosition(3, 0), 2L), 0L, false);

        engine.restoreGame(initial, null);

        engine.move(Direction.LEFT);

        assertTrue(engine.canUndo());

        engine.startNewGame(BoardFactory.square(3));

        assertFalse(engine.canUndo());
        assertNull(engine.getPreviousState());

        assertEquals(9, engine.getState().getBoard().getCellCount());
    }

    @Test
    void shouldDetectVictory() {
        GameState initial = createVictoryCandidate();

        engine.restoreGame(initial, null);

        assertTrue(engine.move(Direction.LEFT));

        GameState result = engine.getState();

        assertEquals(GameStatus.VICTORY, result.getStatus());

        assertTrue(result.isVictoryAchieved());

        assertEquals(2048L, result.getMaxTileValue());

        assertEquals(2048L, result.getScore());
    }

    @Test
    void shouldContinueAfterVictory() {
        engine.restoreGame(createVictoryCandidate(), null);

        engine.move(Direction.LEFT);

        GameState victoryState = engine.getState();

        assertTrue(engine.keepPlaying());

        GameState result = engine.getState();

        assertEquals(GameStatus.ACTIVE, result.getStatus());

        assertTrue(result.isVictoryAchieved());

        assertEquals(victoryState.getTiles(), result.getTiles());

        assertEquals(victoryState.getScore(), result.getScore());
    }

    @Test
    void shouldNotTriggerVictoryAgain() {
        GameState initial = createState(
            Map.of(new CellPosition(0, 0), 2048L, new CellPosition(1, 0), 2048L),
            2048L,
            true
        );

        engine.restoreGame(initial, null);

        assertTrue(engine.move(Direction.LEFT));

        GameState result = engine.getState();

        assertEquals(4096L, result.getMaxTileValue());

        assertEquals(6144L, result.getScore());

        assertEquals(GameStatus.ACTIVE, result.getStatus());

        assertTrue(result.isVictoryAchieved());
    }

    @Test
    void shouldRestoreVictoryFlagAfterUndo() {
        GameState initial = createVictoryCandidate();

        engine.restoreGame(initial, null);

        engine.move(Direction.LEFT);

        assertTrue(engine.getState().isVictoryAchieved());

        assertFalse(engine.canUndo());

        engine.keepPlaying();

        assertTrue(engine.undo());

        assertFalse(engine.getState().isVictoryAchieved());

        assertSame(initial, engine.getState());

        assertTrue(engine.move(Direction.LEFT));

        assertEquals(GameStatus.VICTORY, engine.getState().getStatus());
    }

    @Test
    void shouldFinishGameAfterVictory() {
        engine.restoreGame(createVictoryCandidate(), null);

        engine.move(Direction.LEFT);

        GameState victoryState = engine.getState();

        assertTrue(engine.finishGame());

        assertEquals(GameStatus.FINISHED, engine.getState().getStatus());

        assertEquals(victoryState.getScore(), engine.getState().getScore());

        assertEquals(victoryState.getTiles(), engine.getState().getTiles());

        assertFalse(engine.canUndo());

        assertNull(engine.getPreviousState());
    }

    @Test
    void shouldRejectMovesDuringVictory() {
        engine.restoreGame(createVictoryCandidate(), null);

        engine.move(Direction.LEFT);

        GameState victoryState = engine.getState();

        assertFalse(engine.move(Direction.RIGHT));

        assertSame(victoryState, engine.getState());

        assertFalse(engine.undo());
    }

    @Test
    void shouldRejectVictoryActionsDuringActiveGame() {
        engine.startNewGame(board);

        GameState initial = engine.getState();

        assertFalse(engine.keepPlaying());

        assertFalse(engine.finishGame());

        assertSame(initial, engine.getState());
    }

    @Test
    void shouldDetectGameOverAfterSuccessfulMove() {
        BoardDefinition smallBoard = new BoardDefinition(
            GridType.SQUARE,
            Set.of(new CellPosition(0, 0), new CellPosition(1, 0))
        );

        GameEngine controlledEngine = new GameEngine(createControlledSpawner());

        GameState initial = new GameState(
            smallBoard,
            Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, 0), 2L),
            0L,
            false,
            GameStatus.ACTIVE
        );

        controlledEngine.restoreGame(initial, null);

        assertTrue(controlledEngine.move(Direction.LEFT));

        GameState result = controlledEngine.getState();

        assertEquals(GameStatus.GAME_OVER, result.getStatus());

        assertEquals(4L, result.getScore());

        assertTrue(result.isFull());

        assertFalse(controlledEngine.canUndo());

        assertFalse(controlledEngine.undo());

        assertFalse(controlledEngine.move(Direction.RIGHT));
    }

    @Test
    void shouldPrioritizeVictoryOverGameOver() {
        BoardDefinition smallBoard = new BoardDefinition(
            GridType.SQUARE,
            Set.of(new CellPosition(0, 0), new CellPosition(1, 0))
        );

        GameEngine controlledEngine = new GameEngine(createControlledSpawner());

        GameState initial = new GameState(
            smallBoard,
            Map.of(new CellPosition(0, 0), 1024L, new CellPosition(1, 0), 1024L),
            0L,
            false,
            GameStatus.ACTIVE
        );

        controlledEngine.restoreGame(initial, null);

        assertTrue(controlledEngine.move(Direction.LEFT));

        assertEquals(GameStatus.VICTORY, controlledEngine.getState().getStatus());

        assertTrue(controlledEngine.keepPlaying());

        assertEquals(GameStatus.GAME_OVER, controlledEngine.getState().getStatus());

        assertTrue(controlledEngine.getState().isVictoryAchieved());
    }

    @Test
    void shouldRejectMovesAfterFinishingGame() {
        engine.restoreGame(createVictoryCandidate(), null);

        engine.move(Direction.LEFT);

        engine.finishGame();

        GameState finishedState = engine.getState();

        assertFalse(engine.move(Direction.RIGHT));
        assertFalse(engine.undo());
        assertFalse(engine.keepPlaying());

        assertSame(finishedState, engine.getState());
    }

    @Test
    void shouldRestoreSavedGameWithUndo() {
        GameState previous = createState(Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, 0), 2L), 100L, false);

        GameState current = createState(Map.of(new CellPosition(0, 0), 4L, new CellPosition(3, 3), 2L), 104L, false);

        engine.restoreGame(current, previous);

        assertSame(current, engine.getState());

        assertTrue(engine.canUndo());

        assertTrue(engine.undo());

        assertSame(previous, engine.getState());
    }

    @Test
    void shouldRestoreVictoryState() {
        GameState victoryState = new GameState(
            board,
            Map.of(new CellPosition(0, 0), 2048L, new CellPosition(3, 3), 2L),
            2048L,
            true,
            GameStatus.VICTORY
        );

        engine.restoreGame(victoryState, createVictoryCandidate());

        assertEquals(GameStatus.VICTORY, engine.getState().getStatus());

        assertFalse(engine.canUndo());

        assertTrue(engine.keepPlaying());

        assertTrue(engine.canUndo());
    }

    @Test
    void shouldRestoreEquivalentBoardInstances() {
        GameState previous = new GameState(
            BoardFactory.square(4),
            Map.of(new CellPosition(1, 0), 2L),
            0L,
            false,
            GameStatus.ACTIVE
        );

        GameState current = createState(Map.of(new CellPosition(0, 0), 2L, new CellPosition(3, 3), 4L), 0L, false);

        engine.restoreGame(current, previous);

        assertTrue(engine.canUndo());
    }

    @Test
    void shouldRejectPreviousStateFromDifferentBoard() {
        GameState previous = new GameState(
            BoardFactory.square(3),
            Map.of(new CellPosition(0, 0), 2L),
            0L,
            false,
            GameStatus.ACTIVE
        );

        GameState current = createState(Map.of(new CellPosition(0, 0), 4L), 4L, false);

        assertThrows(IllegalArgumentException.class, () -> engine.restoreGame(current, previous));
    }

    @Test
    void shouldRejectCompletedGameRestoration() {
        GameState completedState = new GameState(
            board,
            Map.of(new CellPosition(0, 0), 2048L),
            2048L,
            true,
            GameStatus.FINISHED
        );

        assertThrows(IllegalArgumentException.class, () -> engine.restoreGame(completedState, null));
    }

    @Test
    void shouldRejectActiveStateWithoutAvailableMoves() {
        Map<CellPosition, Long> tiles = new HashMap<>();

        for (CellPosition position : board.getCells()) {
            long value = (position.x() + position.y()) % 2 == 0 ? 2L : 4L;

            tiles.put(position, value);
        }

        GameState invalidState = createState(tiles, 100L, false);

        assertThrows(IllegalArgumentException.class, () -> engine.restoreGame(invalidState, null));
    }

    @Test
    void shouldPreserveStateOnScoreOverflow() {
        GameState initial = createState(
            Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, 0), 2L),
            Long.MAX_VALUE,
            false
        );

        engine.restoreGame(initial, null);

        assertThrows(ArithmeticException.class, () -> engine.move(Direction.LEFT));

        assertSame(initial, engine.getState());
        assertNull(engine.getPreviousState());
    }

    @Test
    void shouldPerformHexagonalMove() {
        BoardDefinition hexBoard = BoardFactory.hexagonal(1);

        GameEngine controlledEngine = new GameEngine(createControlledSpawner());

        GameState initial = new GameState(
            hexBoard,
            Map.of(new CellPosition(0, 0), 2L, new CellPosition(1, -1), 2L),
            0L,
            false,
            GameStatus.ACTIVE
        );

        controlledEngine.restoreGame(initial, null);

        assertTrue(controlledEngine.move(Direction.UPPER_RIGHT));

        GameState result = controlledEngine.getState();

        assertEquals(4L, result.getTileValue(new CellPosition(1, -1)));

        assertEquals(4L, result.getScore());

        assertEquals(2, result.getOccupiedCellCount());
    }

    @Test
    void shouldRejectPreviousStateWithHigherScore() {
        GameState previous = createState(Map.of(new CellPosition(1, 0), 2L), 200L, false);

        GameState current = createState(Map.of(new CellPosition(0, 0), 2L), 100L, false);

        assertThrows(IllegalArgumentException.class, () -> engine.restoreGame(current, previous));
    }

    @Test
    void shouldRejectPreviousStateWithInvalidStatus() {
        GameState previous = new GameState(
            board,
            Map.of(new CellPosition(0, 0), 2048L),
            2048L,
            true,
            GameStatus.VICTORY
        );

        GameState current = createState(Map.of(new CellPosition(0, 0), 2048L), 2048L, true);

        assertThrows(IllegalArgumentException.class, () -> engine.restoreGame(current, previous));
    }

    @Test
    void shouldRejectInvalidPreviousVictoryFlag() {
        GameState previous = createState(Map.of(new CellPosition(0, 0), 2048L), 100L, true);

        GameState current = createState(Map.of(new CellPosition(0, 0), 2L), 100L, false);

        assertThrows(IllegalArgumentException.class, () -> engine.restoreGame(current, previous));
    }

    @Test
    void shouldRejectGameOverRestoration() {
        Map<CellPosition, Long> tiles = new HashMap<>();

        for (CellPosition position : board.getCells()) {
            long value = (position.x() + position.y()) % 2 == 0 ? 2L : 4L;

            tiles.put(position, value);
        }

        GameState completed = new GameState(board, tiles, 100L, false, GameStatus.GAME_OVER);

        assertThrows(IllegalArgumentException.class, () -> engine.restoreGame(completed, null));
    }

    private GameState createState(Map<CellPosition, Long> tiles, long score, boolean victoryAchieved) {
        return new GameState(board, tiles, score, victoryAchieved, GameStatus.ACTIVE);
    }

    private GameState createVictoryCandidate() {
        return createState(Map.of(new CellPosition(0, 0), 1024L, new CellPosition(1, 0), 1024L), 0L, false);
    }

    private TileSpawner createControlledSpawner() {
        return new TileSpawner(
            new Random() {
                @Override
                public int nextInt(int bound) {
                    return 0;
                }
            }
        );
    }
}
