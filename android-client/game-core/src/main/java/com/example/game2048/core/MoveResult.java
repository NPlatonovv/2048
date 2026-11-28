package com.example.game2048.core;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class MoveResult {

    private final Map<CellPosition, Long> tiles;
    private final long scoreGained;
    private final boolean changed;

    MoveResult(Map<CellPosition, Long> tiles, long scoreGained, boolean changed) {
        this.tiles = Collections.unmodifiableMap(new HashMap<>(tiles));

        this.scoreGained = scoreGained;
        this.changed = changed;
    }

    public Map<CellPosition, Long> getTiles() {
        return tiles;
    }

    public long getScoreGained() {
        return scoreGained;
    }

    public boolean isChanged() {
        return changed;
    }
}
