package com.example.game2048.core;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReplayTraceTest {
    @Test void deterministicReplayWithUndoAndResumeForEveryStandardBoard() {
        List<BoardDefinition> boards = new ArrayList<>();
        for (int size = 3; size <= 6; size++) boards.add(BoardFactory.square(size));
        for (int radius = 1; radius <= 3; radius++) boards.add(BoardFactory.hexagonal(radius));
        for (var board : boards) for (long seed = 0; seed < 10; seed++) {
            var trace = ReplayTrace.start(seed);
            var engine = ReplayTrace.newEngine(seed);
            engine.startNewGame(board);
            Random random = new Random(seed + 500);
            for (int i = 0; i < 300; i++) {
                if (engine.getState().getStatus() == GameStatus.VICTORY) {
                    assertTrue(engine.keepPlaying());
                    trace = trace.append(ReplayTrace.KEEP_PLAYING);
                }
                if (engine.getState().getStatus() != GameStatus.ACTIVE) break;
                if (i % 7 == 0 && engine.canUndo()) {
                    assertTrue(engine.undo());
                    trace = trace.append(ReplayTrace.UNDO);
                } else {
                    var directions = board.getGridType().getDirections();
                    Direction d = directions.get(random.nextInt(directions.size()));
                    if (engine.move(d)) trace = trace.append(ReplayTrace.moveCode(d));
                }
                if (i % 50 == 0) {
                    var restored = trace.reconstruct(board);
                    assertTrue(ReplayTrace.sameState(engine.getState(), restored.getState()));
                    assertTrue(ReplayTrace.sameState(engine.getPreviousState(), restored.getPreviousState()));
                    engine = restored;
                }
            }
            assertTrue(ReplayTrace.sameState(engine.getState(), trace.reconstruct(board).getState()));
        }
    }

    @Test void checksMovementInvariantsOnCustomBoardsWithHoles() {
        Set<CellPosition> square = new HashSet<>();
        for (int x=0;x<9;x++) for (int y=0;y<9;y++) if (x != 4 || y != 4) square.add(new CellPosition(x,y));
        Set<CellPosition> hex = new HashSet<>();
        for (int x=-4;x<=4;x++) for (int y=-4;y<=4;y++) if (Math.abs(x+y)<=4 && (x!=0 || y!=0)) hex.add(new CellPosition(x,y));
        var rng = new Random(73);
        var mover = new MoveProcessor();
        for (BoardDefinition board : List.of(new BoardDefinition(GridType.SQUARE, square), new BoardDefinition(GridType.HEXAGONAL, hex))) {
            for (int trial=0;trial<200;trial++) {
                Map<CellPosition, Long> tiles = new HashMap<>();
                for (var p : board.getCells()) if (rng.nextBoolean()) tiles.put(p, 2L << rng.nextInt(5));
                GameState state = new GameState(board, tiles, 0, false, GameStatus.ACTIVE);
                for (Direction direction : board.getGridType().getDirections()) {
                    var result = mover.move(state, direction);
                    assertEquals(sum(tiles), sum(result.getTiles()));
                    assertEquals(potential(result.getTiles())-potential(tiles), result.getScoreGained());
                    assertTrue(board.getCells().containsAll(result.getTiles().keySet()));
                    assertEquals(!tiles.equals(result.getTiles()), result.isChanged());
                    assertEquals(0L, result.getScoreGained() % 4);
                }
            }
        }
    }
    private static long sum(Map<CellPosition, Long> tiles) { return tiles.values().stream().mapToLong(Long::longValue).sum(); }
    private static long potential(Map<CellPosition, Long> tiles) { return tiles.values().stream().mapToLong(v -> v * Long.numberOfTrailingZeros(v)).sum(); }

    @Test void rejectsInvalidVersionLengthAndActions() {
        assertThrows(IllegalArgumentException.class, () -> new ReplayTrace(2, 1, ""));
        assertThrows(IllegalArgumentException.class, () -> new ReplayTrace(1, 1, "L".repeat(ReplayTrace.MAX_ACTIONS+1)));
        assertThrows(IllegalArgumentException.class, () -> new ReplayTrace(1, 1, "?"));
        assertThrows(IllegalArgumentException.class, () -> new ReplayTrace(1, 1, "X").reconstruct(BoardFactory.square(3)));
        assertThrows(IllegalArgumentException.class, () -> new ReplayTrace(1, 1, "a").reconstruct(BoardFactory.square(3)));
    }
}
