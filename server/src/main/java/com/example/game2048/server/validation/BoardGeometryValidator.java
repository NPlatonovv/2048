package com.example.game2048.server.validation;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.example.game2048.server.dto.request.CellRequest;
import com.example.game2048.server.entity.GridType;

@Component
public class BoardGeometryValidator {

    public static final int MIN_CELLS = 7;

    public static final int SQUARE_SIZE = 9;

    public static final int HEXAGONAL_RADIUS = 4;

    public static final int MAX_SQUARE_CELLS = SQUARE_SIZE * SQUARE_SIZE;

    public static final int MAX_HEXAGONAL_CELLS =
            1 + 3 * HEXAGONAL_RADIUS * (HEXAGONAL_RADIUS + 1);

    public static final int MAX_CELLS = MAX_SQUARE_CELLS;

    public static final int MIN_COORDINATE = -HEXAGONAL_RADIUS;

    public static final int MAX_COORDINATE = SQUARE_SIZE - 1;

    private static final List<Cell> SQUARE_DIRECTIONS =
            List.of(
                    new Cell(1, 0),
                    new Cell(-1, 0),
                    new Cell(0, 1),
                    new Cell(0, -1)
            );

    private static final List<Cell> HEXAGONAL_DIRECTIONS =
            List.of(
                    new Cell(1, 0),
                    new Cell(-1, 0),
                    new Cell(0, 1),
                    new Cell(0, -1),
                    new Cell(1, -1),
                    new Cell(-1, 1)
            );

    public int maxCells(GridType gridType) {
        if (gridType == null) {
            throw new IllegalArgumentException("Grid type is required");
        }
        return switch (gridType) {
            case SQUARE -> MAX_SQUARE_CELLS;
            case HEXAGONAL -> MAX_HEXAGONAL_CELLS;
        };
    }

    public void validate(
            GridType gridType,
            List<CellRequest> cells
    ) {

        int maximumCells = maxCells(gridType);

        if (cells == null) {
            throw new IllegalArgumentException(
                    "Board cells are required"
            );
        }

        if (
                cells.size() < MIN_CELLS
                        || cells.size() > maximumCells
        ) {
            throw new IllegalArgumentException(
                    "Board must contain between " + MIN_CELLS + " and " + maximumCells + " cells"
            );
        }

        Set<Cell> positions = new HashSet<>();

        for (CellRequest cell : cells) {

            if (
                    cell == null
                            || cell.x() == null
                            || cell.y() == null
            ) {
                throw new IllegalArgumentException(
                        "Cell coordinates are required"
                );
            }

            if (
                    !isValidCellPosition(gridType, cell.x(), cell.y())
            ) {
                throw new IllegalArgumentException(
                        "Cell is outside the editor grid"
                );
            }

            Cell position = new Cell(
                    cell.x(),
                    cell.y()
            );

            if (!positions.add(position)) {

                throw new IllegalArgumentException(
                        "Board contains duplicate cells"
                );
            }
        }

        if (!isConnected(gridType, positions)) {

            throw new IllegalArgumentException(
                    "All board cells must be connected"
            );
        }
    }

    private boolean isValidCellPosition(GridType gridType, int x, int y) {
        return switch (gridType) {
            case SQUARE -> x >= 0 && x < SQUARE_SIZE && y >= 0 && y < SQUARE_SIZE;
            case HEXAGONAL -> x >= -HEXAGONAL_RADIUS && x <= HEXAGONAL_RADIUS
                    && y >= -HEXAGONAL_RADIUS && y <= HEXAGONAL_RADIUS
                    && Math.abs(x + y) <= HEXAGONAL_RADIUS;
        };
    }

    private boolean isConnected(
            GridType gridType,
            Set<Cell> cells
    ) {

        List<Cell> directions = switch (gridType) {
            case SQUARE -> SQUARE_DIRECTIONS;
            case HEXAGONAL -> HEXAGONAL_DIRECTIONS;
        };

        Set<Cell> visited = new HashSet<>();

        Queue<Cell> queue = new ArrayDeque<>();

        Cell first = cells.iterator().next();

        visited.add(first);
        queue.add(first);

        while (!queue.isEmpty()) {

            Cell current = queue.remove();

            for (Cell direction : directions) {

                Cell neighbour = new Cell(
                        current.x() + direction.x(),
                        current.y() + direction.y()
                );

                if (
                        cells.contains(neighbour)
                                && visited.add(neighbour)
                ) {
                    queue.add(neighbour);
                }
            }
        }

        return visited.size() == cells.size();
    }

    private record Cell(
            int x,
            int y
    ) {
    }
}