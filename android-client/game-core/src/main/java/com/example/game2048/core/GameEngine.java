package com.example.game2048.core;

import java.util.Map;
import java.util.Objects;

public final class GameEngine {

    private static final long VICTORY_TILE_VALUE = 2048L;

    private final GameFactory gameFactory;
    private final MoveProcessor moveProcessor;
    private final TileSpawner tileSpawner;

    private GameState currentState;
    private GameState previousState;
    private MoveResult lastMoveResult;

    public GameEngine() {
        this(new TileSpawner());
    }

    public GameEngine(TileSpawner tileSpawner) {
        this.tileSpawner = Objects.requireNonNull(tileSpawner);
        this.gameFactory = new GameFactory(tileSpawner);
        this.moveProcessor = new MoveProcessor();
    }

    public GameState startNewGame(BoardDefinition board) {
        currentState = gameFactory.createGame(board);
        previousState = null;
        lastMoveResult = null;

        return currentState;
    }

    public boolean move(Direction direction) {
        Objects.requireNonNull(direction);

        GameState state = getState();

        if (state.getStatus() != GameStatus.ACTIVE) {
            return false;
        }

        MoveResult moveResult = moveProcessor.move(state, direction);

        if (!moveResult.isChanged()) {
            return false;
        }

        long newScore = Math.addExact(state.getScore(), moveResult.getScoreGained());

        Map<CellPosition, Long> newTiles = tileSpawner.spawn(state.getBoard(), moveResult.getTiles());

        boolean newVictory = !state.isVictoryAchieved() && containsVictoryTile(newTiles);

        boolean victoryAchieved = state.isVictoryAchieved() || newVictory;

        GameState nextState = new GameState(state.getBoard(), newTiles, newScore, victoryAchieved, GameStatus.ACTIVE);

        if (newVictory) {
            nextState = changeStatus(nextState, GameStatus.VICTORY);
        } else if (!moveProcessor.hasAvailableMoves(nextState)) {
            nextState = changeStatus(nextState, GameStatus.GAME_OVER);
        }

        previousState = state;
        currentState = nextState;
        lastMoveResult = moveResult;

        return true;
    }

    public boolean canUndo() {
        return currentState != null && previousState != null && currentState.getStatus() == GameStatus.ACTIVE;
    }

    public boolean undo() {
        if (!canUndo()) {
            return false;
        }

        currentState = previousState;
        previousState = null;
        lastMoveResult = null;

        return true;
    }

    public boolean keepPlaying() {
        GameState state = getState();

        if (state.getStatus() != GameStatus.VICTORY) {
            return false;
        }

        GameStatus nextStatus = moveProcessor.hasAvailableMoves(state) ? GameStatus.ACTIVE : GameStatus.GAME_OVER;

        currentState = changeStatus(state, nextStatus);

        return true;
    }

    public boolean finishGame() {
        GameState state = getState();

        if (state.getStatus() != GameStatus.VICTORY) {
            return false;
        }

        currentState = changeStatus(state, GameStatus.FINISHED);

        previousState = null;
        lastMoveResult = null;

        return true;
    }

    public void restoreGame(GameState state, GameState previousState) {
        Objects.requireNonNull(state);

        if (state.getStatus() == GameStatus.FINISHED || state.getStatus() == GameStatus.GAME_OVER) {
            throw new IllegalArgumentException("Cannot restore a completed game");
        }

        if (previousState != null) {
            validatePreviousState(state, previousState);
        }

        if (state.getStatus() == GameStatus.ACTIVE && !moveProcessor.hasAvailableMoves(state)) {
            throw new IllegalArgumentException("Active game must have available moves");
        }

        this.currentState = state;
        this.previousState = previousState;
        this.lastMoveResult = null;
    }

    public boolean hasGame() {
        return currentState != null;
    }

    public GameState getState() {
        if (!hasGame()) {
            throw new IllegalStateException("Game has not been started");
        }

        return currentState;
    }

    public GameState getPreviousState() {
        return previousState;
    }

    public MoveResult getLastMoveResult() {
        return lastMoveResult;
    }

    private boolean containsVictoryTile(Map<CellPosition, Long> tiles) {
        for (long value : tiles.values()) {
            if (value >= VICTORY_TILE_VALUE) {
                return true;
            }
        }

        return false;
    }

    private GameState changeStatus(GameState state, GameStatus status) {
        return new GameState(state.getBoard(), state.getTiles(), state.getScore(), state.isVictoryAchieved(), status);
    }

    private void validatePreviousState(GameState state, GameState previousState) {
        BoardDefinition currentBoard = state.getBoard();
        BoardDefinition previousBoard = previousState.getBoard();

        if (
            currentBoard.getGridType() != previousBoard.getGridType() ||
            !currentBoard.getCells().equals(previousBoard.getCells())
        ) {
            throw new IllegalArgumentException("Previous state must have the same board");
        }

        if (previousState.getStatus() != GameStatus.ACTIVE || !moveProcessor.hasAvailableMoves(previousState)) {
            throw new IllegalArgumentException("Previous state must have been active");
        }

        if (previousState.getScore() > state.getScore()) {
            throw new IllegalArgumentException("Previous score must not exceed current score");
        }

        if (previousState.isVictoryAchieved() && !state.isVictoryAchieved()) {
            throw new IllegalArgumentException("Invalid previous victory state");
        }
    }
}
