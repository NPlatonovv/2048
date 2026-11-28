package com.example.game2048.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public enum GridType {
    SQUARE(Arrays.asList(Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT)),

    HEXAGONAL(
        Arrays.asList(
            Direction.LEFT,
            Direction.RIGHT,
            Direction.UPPER_LEFT,
            Direction.UPPER_RIGHT,
            Direction.LOWER_LEFT,
            Direction.LOWER_RIGHT
        )
    );

    private final List<Direction> directions;

    GridType(List<Direction> directions) {
        this.directions = Collections.unmodifiableList(directions);
    }

    public List<Direction> getDirections() {
        return directions;
    }

    public int getDirectionsCount() {
        return directions.size();
    }

    public boolean supports(Direction direction) {
        return directions.contains(direction);
    }
}
