package com.example.game2048.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MoveResult {

    private final Map<CellPosition, Long> tiles;
    private final long scoreGained;
    private final boolean changed;
    private final List<TileMotion> motions;

    MoveResult(Map<CellPosition, Long> tiles, long scoreGained, boolean changed, List<TileMotion> motions) {
        this.tiles = Collections.unmodifiableMap(new HashMap<>(tiles));

        this.scoreGained = scoreGained;
        this.changed = changed;

        this.motions = Collections.unmodifiableList(new ArrayList<>(motions));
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

    public List<TileMotion> getMotions() {
        return motions;
    }
}
