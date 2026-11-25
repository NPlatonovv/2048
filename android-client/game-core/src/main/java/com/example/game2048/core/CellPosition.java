package com.example.game2048.core;

public record CellPosition (int x, int y) {

    public CellPosition move(Direction direction) {
        return new CellPosition(
                x + direction.getDx(),
                y + direction.getDy()    
        );
    }
}