package com.example.game2048.core;

public enum GridType {
    SQUARE(4),
    HEXAGONAL(6);

    private final int directionCount;

    GridType(int directionCount) {
        this.directionCount = directionCount;
    }

    public int getDirectionCount() {
        return directionCount;
    }
}
