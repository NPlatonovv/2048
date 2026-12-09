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

    public static final int MAX_CELLS = 61;

    public static final int MIN_COORDINATE = -60;

    public static final int MAX_COORDINATE = 60;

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

    public void validate(
            GridType gridType,
            List<CellRequest> cells
    ) {

        if (gridType == null) {
            throw new IllegalArgumentException(
                    "Grid type is required"
            );
        }

        if (cells == null) {
            throw new IllegalArgumentException(
                    "Board cells are required"
            );
        }

        if (
                cells.size() < MIN_CELLS
                        || cells.size() > MAX_CELLS
        ) {
            throw new IllegalArgumentException(
                    "Board must contain between 7 and 61 cells"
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
                    !isValidCoordinate(cell.x())
                            || !isValidCoordinate(cell.y())
            ) {
                throw new IllegalArgumentException(
                        "Cell coordinates must be between -60 and 60"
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

    private boolean isValidCoordinate(int value) {

        return value >= MIN_COORDINATE
                && value <= MAX_COORDINATE;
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