package com.example.game2048.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class MoveProcessor {

    public MoveResult move(GameState state, Direction direction) {
        Objects.requireNonNull(state);
        Objects.requireNonNull(direction);

        BoardDefinition board = state.getBoard();

        if (!board.getGridType().supports(direction)) {
            throw new IllegalArgumentException("Direction is not supported by this grid");
        }

        Map<CellPosition, Long> result = new HashMap<>();

        List<TileMotion> motions = new ArrayList<>();

        long scoreGained = 0L;

        for (CellPosition position : board.getCells()) {
            CellPosition next = position.move(direction);

            if (board.contains(next)) {
                continue;
            }

            List<CellPosition> line = collectLine(board, position, direction);

            long lineScore = processLine(line, state, result, motions);

            scoreGained = Math.addExact(scoreGained, lineScore);
        }

        boolean changed = !result.equals(state.getTiles());

        if (!changed) {
            motions.clear();
        }

        return new MoveResult(result, scoreGained, changed, motions);
    }

    private List<CellPosition> collectLine(BoardDefinition board, CellPosition start, Direction direction) {
        List<CellPosition> line = new ArrayList<>();

        CellPosition current = start;

        while (board.contains(current)) {
            line.add(current);

            current = new CellPosition(current.x() - direction.getDx(), current.y() - direction.getDy());
        }

        return line;
    }

    private long processLine(
        List<CellPosition> line,
        GameState state,
        Map<CellPosition, Long> result,
        List<TileMotion> motions
    ) {
        List<CellPosition> occupiedCells = new ArrayList<>();

        for (CellPosition position : line) {
            if (!state.isEmpty(position)) {
                occupiedCells.add(position);
            }
        }

        long scoreGained = 0L;

        int targetIndex = 0;
        int sourceIndex = 0;

        while (sourceIndex < occupiedCells.size()) {
            CellPosition source = occupiedCells.get(sourceIndex);

            CellPosition target = line.get(targetIndex);

            long value = state.getTileValue(source);

            motions.add(new TileMotion(source, target, value));

            if (sourceIndex + 1 < occupiedCells.size()) {
                CellPosition nextSource = occupiedCells.get(sourceIndex + 1);

                long nextValue = state.getTileValue(nextSource);

                if (value == nextValue) {
                    motions.add(new TileMotion(nextSource, target, nextValue));

                    value = Math.addExact(value, nextValue);

                    scoreGained = Math.addExact(scoreGained, value);

                    sourceIndex++;
                }
            }

            result.put(target, value);

            sourceIndex++;
            targetIndex++;
        }

        return scoreGained;
    }

    public boolean hasAvailableMoves(GameState state) {
        Objects.requireNonNull(state);

        BoardDefinition board = state.getBoard();

        for (Map.Entry<CellPosition, Long> entry : state.getTiles().entrySet()) {
            CellPosition position = entry.getKey();
            long value = entry.getValue();

            for (Direction direction : board.getGridType().getDirections()) {
                CellPosition neighbor = position.move(direction);

                if (!board.contains(neighbor)) {
                    continue;
                }

                long neighborValue = state.getTileValue(neighbor);

                if (neighborValue == 0L || neighborValue == value) {
                    return true;
                }
            }
        }

        return false;
    }
}
