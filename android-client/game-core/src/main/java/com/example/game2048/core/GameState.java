package com.example.game2048.core;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class GameState {

    private final BoardDefinition board;
    private final Map<CellPosition, Long> tiles;
    private final long score;
    private final boolean victoryAchieved;
    private final GameStatus status;

    public GameState(
        BoardDefinition board,
        Map<CellPosition, Long> tiles,
        long score,
        boolean victoryAchieved,
        GameStatus status
    ) {
        this.board = board;
        this.status = status;

        Objects.requireNonNull(tiles);

        if (score < 0) {
            throw new IllegalArgumentException("Score must be not negative");
        }

        if ((status == GameStatus.VICTORY || status == GameStatus.FINISHED) && !victoryAchieved) {
            throw new IllegalArgumentException("Game status required achieved victory");
        }

        Map<CellPosition, Long> copy = new HashMap<>();

        for (Map.Entry<CellPosition, Long> entry : tiles.entrySet()) {
            CellPosition position = Objects.requireNonNull(entry.getKey());

            long value = Objects.requireNonNull(entry.getValue());

            if (!board.contains(position)) {
                throw new IllegalArgumentException("Tile position is outside the board");
            }

            if (!isValidTileValue(value)) {
                throw new IllegalArgumentException("Invalid tile value: " + value);
            }

            if (value >= 2048 && !victoryAchieved) {
                throw new IllegalArgumentException("Victory must be recorded");
            }

            copy.put(position, value);
        }

        this.tiles = Collections.unmodifiableMap(copy);
        this.score = score;
        this.victoryAchieved = victoryAchieved;
    }

    public BoardDefinition getBoard() {
        return board;
    }

    public Map<CellPosition, Long> getTiles() {
        return tiles;
    }

    public long getScore() {
        return score;
    }

    public boolean isVictoryAchieved() {
        return victoryAchieved;
    }

    public GameStatus getStatus() {
        return status;
    }

    public long getTileValue(CellPosition position) {
        validatePosition(position);

        return tiles.getOrDefault(position, 0L);
    }

    public boolean isEmpty(CellPosition position) {
        return getTileValue(position) == 0L;
    }

    public int getOccupiedCellCount() {
        return tiles.size();
    }

    public int getEmptyCellCount() {
        return board.getCellCount() - tiles.size();
    }

    public boolean isFull() {
        return getEmptyCellCount() == 0;
    }

    public long getMaxTileValue() {
        long max = 0L;

        for (long value : tiles.values()) {
            max = Math.max(max, value);
        }

        return max;
    }

    private void validatePosition(CellPosition position) {
        Objects.requireNonNull(position);

        if (!board.contains(position)) {
            throw new IllegalArgumentException("Cell position is outside the board");
        }
    }

    private static boolean isValidTileValue(long value) {
        return value >= 2 && (value & (value - 1)) == 0;
    }
}
