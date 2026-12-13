package com.example.game2048.core;

import java.util.Objects;
import java.util.Random;

public record ReplayTrace(int version, long seed, String actions) {
    public static final int VERSION = 1;
    public static final int MAX_ACTIONS = 20_000;
    public static final char UNDO = 'X';
    public static final char KEEP_PLAYING = 'K';
    public static final char FINISH = 'F';

    public ReplayTrace {
        Objects.requireNonNull(actions);
        if (version != VERSION || actions.length() > MAX_ACTIONS) {
            throw new IllegalArgumentException("Unsupported replay version or length");
        }
        for (int i = 0; i < actions.length(); i++) {
            if ("UDLRabcdXKF".indexOf(actions.charAt(i)) < 0) {
                throw new IllegalArgumentException("Unknown replay action");
            }
        }
    }

    public static ReplayTrace start(long seed) { return new ReplayTrace(VERSION, seed, ""); }

    public static GameEngine newEngine(long seed) { return new GameEngine(new TileSpawner(new Random(seed))); }

    public static char moveCode(Direction direction) {
        return switch (direction) {
            case UP -> 'U'; case DOWN -> 'D'; case LEFT -> 'L'; case RIGHT -> 'R';
            case UPPER_LEFT -> 'a'; case UPPER_RIGHT -> 'b';
            case LOWER_LEFT -> 'c'; case LOWER_RIGHT -> 'd';
        };
    }

    private static Direction direction(char code) {
        return switch (code) {
            case 'U' -> Direction.UP; case 'D' -> Direction.DOWN;
            case 'L' -> Direction.LEFT; case 'R' -> Direction.RIGHT;
            case 'a' -> Direction.UPPER_LEFT; case 'b' -> Direction.UPPER_RIGHT;
            case 'c' -> Direction.LOWER_LEFT; case 'd' -> Direction.LOWER_RIGHT;
            default -> throw new IllegalArgumentException("Unknown movement");
        };
    }

    public ReplayTrace append(char action) {
        return new ReplayTrace(version, seed, actions + action);
    }

    public GameEngine reconstruct(BoardDefinition board) {
        GameEngine engine = newEngine(seed);
        engine.startNewGame(board);
        for (int i = 0; i < actions.length(); i++) {
            char action = actions.charAt(i);
            boolean applied = switch (action) {
                case UNDO -> engine.undo();
                case KEEP_PLAYING -> engine.keepPlaying();
                case FINISH -> engine.finishGame();
                default -> engine.move(direction(action));
            };
            if (!applied) throw new IllegalArgumentException("Illegal replay action at index " + i);
        }
        return engine;
    }

    public static boolean sameState(GameState first, GameState second) {
        if (first == null || second == null) return first == second;
        return first.getBoard().getGridType() == second.getBoard().getGridType()
                && first.getBoard().getCells().equals(second.getBoard().getCells())
                && first.getTiles().equals(second.getTiles()) && first.getScore() == second.getScore()
                && first.isVictoryAchieved() == second.isVictoryAchieved() && first.getStatus() == second.getStatus();
    }
}
