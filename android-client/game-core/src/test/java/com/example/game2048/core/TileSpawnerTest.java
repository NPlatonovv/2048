package com.example.game2048.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TileSpawnerTest {

    private final BoardDefinition board = BoardFactory.square(4);

    private final TileSpawner spawner = new TileSpawner(new Random(42));

    @Test
    void shouldSpawnOneTileWithoutModifyingOriginal() {
        Map<CellPosition, Long> tiles = new HashMap<>();

        CellPosition occupied = new CellPosition(0, 0);

        tiles.put(occupied, 8L);

        Map<CellPosition, Long> result = spawner.spawn(board, tiles);

        assertEquals(2, result.size());
        assertEquals(8L, result.get(occupied).longValue());

        assertEquals(Map.of(occupied, 8L), tiles);

        for (long value : result.values()) {
            assertTrue(value == 2L || value == 4L || value == 8L);
        }
    }

    @Test
    void shouldSpawnTileInOnlyAvailableCell() {
        Map<CellPosition, Long> tiles = new HashMap<>();

        CellPosition emptyCell = new CellPosition(3, 3);

        for (CellPosition position : board.getCells()) {
            if (!position.equals(emptyCell)) {
                tiles.put(position, 8L);
            }
        }

        Map<CellPosition, Long> result = spawner.spawn(board, tiles);

        assertEquals(16, result.size());

        long value = result.get(emptyCell);

        assertTrue(value == 2L || value == 4L);

        for (CellPosition position : tiles.keySet()) {
            assertEquals(tiles.get(position), result.get(position));
        }
    }

    @Test
    void shouldNotSpawnTileOnFullBoard() {
        Map<CellPosition, Long> tiles = new HashMap<>();

        for (CellPosition position : board.getCells()) {
            tiles.put(position, 2L);
        }

        TileSpawner fullBoardSpawner = new TileSpawner(
            new Random() {
                @Override
                public int nextInt(int bound) {
                    throw new AssertionError("Random must not be called");
                }
            }
        );

        Map<CellPosition, Long> result = fullBoardSpawner.spawn(board, tiles);

        assertEquals(tiles, result);
        assertEquals(16, result.size());
    }

    @Test
    void shouldRespectCustomBoardGeometry() {
        BoardDefinition customBoard = new BoardDefinition(
            GridType.HEXAGONAL,
            Set.of(new CellPosition(0, 0), new CellPosition(1, 0), new CellPosition(0, 1))
        );

        Map<CellPosition, Long> tiles = Map.of(new CellPosition(0, 0), 8L, new CellPosition(1, 0), 16L);

        Map<CellPosition, Long> result = spawner.spawn(customBoard, tiles);

        assertEquals(3, result.size());

        assertTrue(result.containsKey(new CellPosition(0, 1)));

        assertTrue(customBoard.getCells().containsAll(result.keySet()));
    }

    @Test
    void shouldProduceSameResultWithSameSeed() {
        TileSpawner first = new TileSpawner(new Random(42));

        TileSpawner second = new TileSpawner(new Random(42));

        Map<CellPosition, Long> firstTiles = Map.of();
        Map<CellPosition, Long> secondTiles = Map.of();

        for (int i = 0; i < 5; i++) {
            firstTiles = first.spawn(board, firstTiles);
            secondTiles = second.spawn(board, secondTiles);

            assertEquals(firstTiles, secondTiles);
        }
    }

    @Test
    void shouldReturnUnmodifiableTiles() {
        Map<CellPosition, Long> result = spawner.spawn(board, Map.of());

        assertThrows(UnsupportedOperationException.class, result::clear);
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9 })
    void shouldGenerateCorrectTileValue(int randomValue) {
        TileSpawner controlledSpawner = new TileSpawner(
            new Random() {
                private int callCount = 0;

                @Override
                public int nextInt(int bound) {
                    if (callCount++ == 0) {
                        assertEquals(16, bound);
                        return 0;
                    }

                    assertEquals(10, bound);

                    return randomValue;
                }
            }
        );

        Map<CellPosition, Long> result = controlledSpawner.spawn(board, Map.of());

        long expectedValue = randomValue < 9 ? 2L : 4L;

        assertEquals(1, result.size());

        assertEquals(expectedValue, result.get(new CellPosition(0, 0)).longValue());
    }
}
