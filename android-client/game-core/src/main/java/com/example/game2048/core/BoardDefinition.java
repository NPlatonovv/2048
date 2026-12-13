package com.example.game2048.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;

public final class BoardDefinition {

    private final GridType gridType;
    private final Set<CellPosition> cells;
    private final List<CellPosition> orderedCells;
    private final Map<Direction, List<List<CellPosition>>> lines;

    public BoardDefinition(GridType gridType, Set<CellPosition> cells) {
        this.gridType = Objects.requireNonNull(gridType);
        Objects.requireNonNull(cells);

        Set<CellPosition> copy = new HashSet<>(cells);

        if (copy.contains(null)) {
            throw new IllegalArgumentException("Board cells must not contain null");
        }

        this.cells = Collections.unmodifiableSet(copy);

        if (this.cells.size() < 2) {
            throw new IllegalArgumentException("Board must contain at least two cells");
        }

        if (!isConnected()) {
            throw new IllegalArgumentException("Board cells must be connected");
        }
        List<CellPosition> ordered = new ArrayList<>(this.cells);
        ordered.sort(Comparator.comparingInt(CellPosition::x).thenComparingInt(CellPosition::y));
        orderedCells = Collections.unmodifiableList(ordered);
        Map<Direction, List<List<CellPosition>>> calculated = new EnumMap<>(Direction.class);
        for (Direction direction : gridType.getDirections()) {
            List<List<CellPosition>> segments = new ArrayList<>();
            for (CellPosition position : this.cells) {
                if (contains(position.move(direction))) continue;
                List<CellPosition> segment = new ArrayList<>();
                CellPosition current = position;
                while (contains(current)) {
                    segment.add(current);
                    current = new CellPosition(current.x() - direction.getDx(), current.y() - direction.getDy());
                }
                segments.add(Collections.unmodifiableList(segment));
            }
            calculated.put(direction, Collections.unmodifiableList(segments));
        }
        lines = Collections.unmodifiableMap(calculated);
    }

    List<CellPosition> orderedCells() { return orderedCells; }

    List<List<CellPosition>> lines(Direction direction) { return lines.get(direction); }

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

        while (!queue.isEmpty()) {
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
