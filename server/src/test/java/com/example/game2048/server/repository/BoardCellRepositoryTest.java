package com.example.game2048.server.repository;

import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.example.game2048.server.entity.Board;
import com.example.game2048.server.entity.BoardCell;
import com.example.game2048.server.entity.BoardCellId;
import com.example.game2048.server.entity.GridType;
import com.example.game2048.server.entity.Player;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BoardCellRepositoryTest {

    @Autowired
    private BoardCellRepository boardCellRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldLoadCellByCompositeIdentifier() {

        BoardCellId id = new BoardCellId(
                "square-4",
                2,
                3
        );

        BoardCell cell = boardCellRepository
                .findById(id)
                .orElseThrow();

        assertEquals(id, cell.getId());
        assertEquals(2, cell.getX());
        assertEquals(3, cell.getY());

        assertEquals(
                "square-4",
                cell.getBoard().getId()
        );
    }

    @Test
    void shouldReturnEmptyForMissingCell() {

        BoardCellId id = new BoardCellId(
                "square-4",
                100,
                100
        );

        assertTrue(
                boardCellRepository.findById(id)
                        .isEmpty()
        );
    }

    @Test
    void shouldLoadAllSquareBoardCells() {

        List<BoardCell> cells = boardCellRepository
                .findAllById_BoardIdOrderById_XAscId_YAsc(
                        "square-4"
                );

        assertEquals(16, cells.size());

        assertEquals(0, cells.getFirst().getX());
        assertEquals(0, cells.getFirst().getY());

        assertEquals(3, cells.getLast().getX());
        assertEquals(3, cells.getLast().getY());
    }

    @Test
    void shouldCountHexagonalBoardCells() {

        assertEquals(
                7L,
                boardCellRepository.countById_BoardId(
                        "hex-7"
                )
        );

        assertEquals(
                19L,
                boardCellRepository.countById_BoardId(
                        "hex-19"
                )
        );

        assertEquals(
                37L,
                boardCellRepository.countById_BoardId(
                        "hex-37"
                )
        );
    }

    @Test
    void shouldSaveCellWithNegativeCoordinates() {

        Board board = createCustomBoard();

        BoardCell cell = new BoardCell(
                board,
                -2,
                1
        );

        entityManager.persist(cell);
        entityManager.flush();
        entityManager.clear();

        BoardCell loaded = boardCellRepository
                .findById(
                        new BoardCellId(
                                board.getId(),
                                -2,
                                1
                        )
                )
                .orElseThrow();

        assertEquals(-2, loaded.getX());
        assertEquals(1, loaded.getY());

        assertEquals(
                board.getId(),
                loaded.getBoard().getId()
        );
    }

    @Test
    void shouldSaveMultipleBoardCells() {

        Board board = createCustomBoard();

        List<BoardCell> cells = List.of(
                new BoardCell(board, 0, 0),
                new BoardCell(board, 1, 0),
                new BoardCell(board, 0, 1),
                new BoardCell(board, -1, 1),
                new BoardCell(board, -1, 0),
                new BoardCell(board, 0, -1),
                new BoardCell(board, 1, -1)
        );

        cells.forEach(entityManager::persist);

        entityManager.flush();
        entityManager.clear();

        assertEquals(
                7L,
                boardCellRepository.countById_BoardId(
                        board.getId()
                )
        );
    }

    @Test
    void shouldCompareCompositeIdentifiersByValue() {

        BoardCellId first = new BoardCellId(
                "square-4",
                1,
                2
        );

        BoardCellId second = new BoardCellId(
                "square-4",
                1,
                2
        );

        BoardCellId different = new BoardCellId(
                "square-4",
                2,
                1
        );

        assertEquals(first, second);

        assertEquals(
                first.hashCode(),
                second.hashCode()
        );

        assertNotEquals(first, different);
    }

    private Board createCustomBoard() {

        Player owner = playerRepository.saveAndFlush(
                new Player(
                        UUID.randomUUID().toString(),
                        "TestPlayer"
                )
        );

        return boardRepository.saveAndFlush(
                new Board(
                        UUID.randomUUID().toString(),
                        owner,
                        "Hexagonal Board",
                        GridType.HEXAGONAL
                )
        );
    }
}