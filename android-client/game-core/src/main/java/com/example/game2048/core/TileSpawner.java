package com.example.game2048.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

public final class TileSpawner {

    private static final long COMMON_TILE_VALUE = 2L;
    private static final long RARE_TILE_VALUE = 4L;

    private static final int PROBABILITY_RANGE = 10;
    private static final int COMMON_TILE_THRESHOLD = 9;

    private final Random random;

    public TileSpawner() {
        this.random = new Random();
    }

    public TileSpawner(Random random) {
        this.random = Objects.requireNonNull(random);
    }

    Map<CellPosition, Long> spawn(BoardDefinition board, Map<CellPosition, Long> tiles) {
        Objects.requireNonNull(board);
        Objects.requireNonNull(tiles);

        Map<CellPosition, Long> result = new HashMap<>(tiles);

        List<CellPosition> emptyCells = findEmptyCells(board, tiles);

        if (emptyCells.isEmpty()) {
            return Collections.unmodifiableMap(result);
        }

        int index = random.nextInt(emptyCells.size());

        CellPosition position = emptyCells.get(index);
        long value = generateTileValue();

        result.put(position, value);

        return Collections.unmodifiableMap(result);
    }

    private List<CellPosition> findEmptyCells(BoardDefinition board, Map<CellPosition, Long> tiles) {
        List<CellPosition> emptyCells = new ArrayList<>();

        for (CellPosition position : board.getCells()) {
            if (!tiles.containsKey(position)) {
                emptyCells.add(position);
            }
        }

        emptyCells.sort(Comparator.comparingInt(CellPosition::x).thenComparingInt(CellPosition::y));

        return emptyCells;
    }

    private long generateTileValue() {
        return random.nextInt(PROBABILITY_RANGE) < COMMON_TILE_THRESHOLD ? COMMON_TILE_VALUE : RARE_TILE_VALUE;
    }
}
