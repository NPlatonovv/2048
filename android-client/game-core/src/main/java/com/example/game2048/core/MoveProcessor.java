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

        long scoreGained = 0L;

        for (CellPosition position : board.getCells()) {
            CellPosition next = position.move(direction);

            if (board.contains(next)) {
                continue;
            }

            List<CellPosition> line = collectLine(board, position, direction);

            long lineScore = processLine(line, state, result);

            scoreGained = Math.addExact(scoreGained, lineScore);
        }

        boolean changed = !result.equals(state.getTiles());

        return new MoveResult(result, scoreGained, changed);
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

    private long processLine(List<CellPosition> line, GameState state, Map<CellPosition, Long> result) {
        List<Long> values = new ArrayList<>();

        for (CellPosition position : line) {
            long value = state.getTileValue(position);

            if (value != 0L) {
                values.add(value);
            }
        }

        long scoreGained = 0L;
        int targetIndex = 0;
        int index = 0;

        while (index < values.size()) {
            long value = values.get(index);

            if (index + 1 < values.size() && value == values.get(index + 1)) {
                value = Math.addExact(value, value); // Защита от переполнения лонга. Выбросит AriphmeticEx вместо неправильного числа

                scoreGained = Math.addExact(scoreGained, value);

                index += 2;
            } else {
                index++;
            }

            CellPosition target = line.get(targetIndex);

            result.put(target, value);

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
