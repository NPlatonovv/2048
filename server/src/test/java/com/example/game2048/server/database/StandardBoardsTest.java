package com.example.game2048.server.database;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class StandardBoardsTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldCreateExactlySevenStandardBoards() {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM boards
                WHERE board_type = 'STANDARD'
                """,
                Long.class
        );

        assertEquals(7L, count);
    }

    @Test
    void shouldCreateAllStandardBoardIdentifiers() {

        List<String> identifiers =
                jdbcTemplate.queryForList(
                        """
                        SELECT id
                        FROM boards
                        WHERE board_type = 'STANDARD'
                        """,
                        String.class
                );

        assertEquals(
                Set.of(
                        "square-3",
                        "square-4",
                        "square-5",
                        "square-6",
                        "hex-7",
                        "hex-19",
                        "hex-37"
                ),
                new HashSet<>(identifiers)
        );
    }

    @Test
    void shouldCreate149StandardBoardCells() {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM board_cells AS c
                JOIN boards AS b
                  ON b.id = c.board_id
                WHERE b.board_type = 'STANDARD'
                """,
                Long.class
        );

        assertEquals(149L, count);
    }

    @Test
    void shouldNotAssignOwnersToStandardBoards() {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM boards
                WHERE board_type = 'STANDARD'
                  AND owner_id IS NOT NULL
                """,
                Long.class
        );

        assertEquals(0L, count);
    }

    @Test
    void shouldPublishAllStandardBoards() {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM boards
                WHERE board_type = 'STANDARD'
                  AND status = 'PUBLISHED'
                """,
                Long.class
        );

        assertEquals(7L, count);
    }

    @ParameterizedTest
    @CsvSource({
            "square-3, 3",
            "square-4, 4",
            "square-5, 5",
            "square-6, 6"
    })
    void shouldCreateCorrectSquareGeometry(
            String boardId,
            int size
    ) {

        Set<Cell> expected = new HashSet<>();

        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                expected.add(new Cell(x, y));
            }
        }

        Set<Cell> actual = loadCells(boardId);

        assertEquals(size * size, actual.size());

        assertEquals(expected, actual);

        assertEquals(
                "SQUARE",
                loadGridType(boardId)
        );
    }

    @ParameterizedTest
    @CsvSource({
            "hex-7, 1, 7",
            "hex-19, 2, 19",
            "hex-37, 3, 37"
    })
    void shouldCreateCorrectHexagonalGeometry(
            String boardId,
            int radius,
            int expectedCellCount
    ) {

        Set<Cell> expected = new HashSet<>();

        for (int x = -radius; x <= radius; x++) {

            for (int y = -radius; y <= radius; y++) {

                if (Math.abs(x + y) <= radius) {

                    expected.add(
                            new Cell(x, y)
                    );
                }
            }
        }

        Set<Cell> actual = loadCells(boardId);

        assertEquals(
                expectedCellCount,
                actual.size()
        );

        assertEquals(expected, actual);

        assertEquals(
                "HEXAGONAL",
                loadGridType(boardId)
        );
    }

    private Set<Cell> loadCells(String boardId) {

        List<Cell> cells = jdbcTemplate.query(
                """
                SELECT x, y
                FROM board_cells
                WHERE board_id = ?
                """,
                (resultSet, rowNumber) ->
                        new Cell(
                                resultSet.getInt("x"),
                                resultSet.getInt("y")
                        ),
                boardId
        );

        return new HashSet<>(cells);
    }

    private String loadGridType(String boardId) {

        return jdbcTemplate.queryForObject(
                """
                SELECT grid_type
                FROM boards
                WHERE id = ?
                """,
                String.class,
                boardId
        );
    }

    private record Cell(
            int x,
            int y
    ) {
    }
}