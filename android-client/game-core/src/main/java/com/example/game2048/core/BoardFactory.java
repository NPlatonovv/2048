package com.example.game2048.core;

import java.util.HashSet;
import java.util.Set;

public final class BoardFactory {

    private BoardFactory() {
    }

    public static BoardDefinition square(int size) {

        if (size < 3 || size > 6) {
            throw new IllegalArgumentException(
                "Square board size must be between 3 and 6"
            );
        }

        Set<CellPosition> cells = new HashSet<>();

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                cells.add(new CellPosition(x,y));
            }
        }
        
        return new BoardDefinition(GridType.SQUARE, cells);
    }

    public static BoardDefinition hexagonal(int radius) {
        if (radius < 1 || radius > 3) {
            throw new IllegalArgumentException(
                "Hexagonal board radius must be between 1 and 3"
            );
        }

        Set<CellPosition> cells = new HashSet<>();

        for (int q = -radius; q <= radius; q++) {
            for (int r = -radius; r <= radius; r++) {
                int s = -q - r;

                if (Math.abs(s) <= radius) {
                    cells.add(new CellPosition(q,r));
                }
            }
        }

        return new BoardDefinition(GridType.HEXAGONAL, cells);
    }
}