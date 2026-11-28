package com.example.game2048.core;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

public final class GameFactory {

    private static final int INITIAL_TILE_COUNT = 2;

    private final TileSpawner tileSpawner;
    private final MoveProcessor moveProcessor;

    public GameFactory() {
        this(new TileSpawner());
    }

    public GameFactory(TileSpawner tileSpawner) {
        this.tileSpawner = Objects.requireNonNull(tileSpawner);
        this.moveProcessor = new MoveProcessor();
    }

    public GameState createGame(BoardDefinition board) {
        Objects.requireNonNull(board);

        Map<CellPosition, Long> tiles = Collections.emptyMap();

        for (int i = 0; i < INITIAL_TILE_COUNT; i++) {
            tiles = tileSpawner.spawn(board, tiles);
        }

        GameState state = new GameState(board, tiles, 0L, false, GameStatus.ACTIVE);

        if (!moveProcessor.hasAvailableMoves(state)) {
            return new GameState(board, tiles, 0L, false, GameStatus.GAME_OVER);
        }

        return state;
    }
}
