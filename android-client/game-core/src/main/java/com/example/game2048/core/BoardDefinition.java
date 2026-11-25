package com.example.game2048.core;

import java.util.Objects;
import java.util.Set;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.Queue;

public final class BoardDefinition {

    private final GridType gridType;
    private final Set<CellPosition> cells;

    public BoardDefinition(
        GridType gridType,
        Set<CellPosition> cells
    ) {
        this.gridType = gridType;
        Objects.requireNonNull(cells);

        Set<CellPosition> copy = new HashSet<>(cells);

        if (copy.contains(null)) {
            throw new IllegalArgumentException(
                    "Board cells must not contain null"
            );
        }

        this.cells = Collections.unmodifiableSet(copy);

        if (this.cells.size() < 2) {
            throw new IllegalArgumentException(
                "Board must contain at least two cells"
            );
        }

        if (isConnected()) {
            throw new IllegalArgumentException(
                "Board cells must be connected"
            );
        }
    }

    public GridType getGridType() {
        return gridType;
    }

    public Set<CellPosition> getCells() {
        return cells;
    }

    public int getCellCount() {
        return cells.size();
    }

    public boolean contains(CellPosition position) {
        return cells.contains(position);
    }

    //TODO: Нужно ещё раз изучить
    // Проверка связности (алгоритм поиска в ширину (BFS)) 
    private boolean isConnected() {
        Set<CellPosition> visited = new HashSet<>();
        Queue<CellPosition> queue = new ArrayDeque<>();

        CellPosition start = cells.iterator().next();

        visited.add(start);
        queue.add(start);

        while(!queue.isEmpty()) {
            CellPosition current = queue.remove();

            for (Direction direction : gridType.getDirections()) {
                CellPosition neighbor = current.move(direction);

                if (cells.contains(neighbor) && visited.add(neighbor)) {
                    queue.add(neighbor);
                }
            }
        }

        return visited.size() == cells.size();
    }
}