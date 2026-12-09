package com.example.game2048.server.repository;

import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.example.game2048.server.entity.Board;
import com.example.game2048.server.entity.BoardStatus;
import com.example.game2048.server.entity.BoardType;
import com.example.game2048.server.entity.GridType;
import com.example.game2048.server.entity.Player;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BoardRepositoryTest {

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldLoadStandardBoard() {

        Board board = boardRepository
                .findById("square-4")
                .orElseThrow();

        assertEquals("square-4", board.getId());

        assertEquals(
                GridType.SQUARE,
                board.getGridType()
        );

        assertEquals(
                BoardType.STANDARD,
                board.getBoardType()
        );

        assertEquals(
                BoardStatus.PUBLISHED,
                board.getStatus()
        );

        assertNull(board.getOwner());

        assertTrue(board.isPublished());
        assertFalse(board.isCustom());
    }

    @Test
    void shouldLoadAllStandardBoards() {

        List<Board> boards = boardRepository
                .findAllByBoardTypeOrderByIdAsc(
                        BoardType.STANDARD
                );

        assertEquals(7, boards.size());

        assertTrue(
                boards.stream().allMatch(
                        Board::isPublished
                )
        );
    }

    @Test
    void shouldSaveCustomBoard() {

        Player owner = createPlayer();

        Board saved = createBoard(
                owner,
                "Custom Board",
                GridType.HEXAGONAL
        );

        entityManager.clear();

        Board loaded = boardRepository
                .findById(saved.getId())
                .orElseThrow();

        assertEquals(
                owner.getId(),
                loaded.getOwner().getId()
        );

        assertEquals(
                "Custom Board",
                loaded.getName()
        );

        assertEquals(
                GridType.HEXAGONAL,
                loaded.getGridType()
        );

        assertEquals(
                BoardType.CUSTOM,
                loaded.getBoardType()
        );

        assertTrue(loaded.isPublished());
        assertTrue(loaded.isCustom());
    }

    @Test
    void shouldFindBoardsOwnedByPlayer() {

        Player owner = createPlayer();
        Player anotherOwner = createPlayer();

        Board first = createBoard(
                owner,
                "First Board",
                GridType.SQUARE
        );

        Board second = createBoard(
                owner,
                "Second Board",
                GridType.HEXAGONAL
        );

        second.hide();

        createBoard(
                anotherOwner,
                "Another Player Board",
                GridType.SQUARE
        );

        entityManager.flush();
        entityManager.clear();

        List<Board> boards = boardRepository
                .findAllByOwner_IdOrderByCreatedAtDescIdAsc(
                        owner.getId()
                );

        assertEquals(2, boards.size());

        assertTrue(
                boards.stream().anyMatch(
                        board -> board.getId()
                                .equals(first.getId())
                )
        );

        assertTrue(
                boards.stream().anyMatch(
                        board -> board.getId()
                                .equals(second.getId())
                )
        );

        assertTrue(
                boards.stream().allMatch(
                        board -> board.getOwner()
                                .getId()
                                .equals(owner.getId())
                )
        );
    }

    @Test
    void shouldCheckBoardOwnership() {

        Player owner = createPlayer();
        Player anotherOwner = createPlayer();

        Board board = createBoard(
                owner,
                "Custom Board",
                GridType.SQUARE
        );

        assertTrue(
                boardRepository.existsByIdAndOwner_Id(
                        board.getId(),
                        owner.getId()
                )
        );

        assertFalse(
                boardRepository.existsByIdAndOwner_Id(
                        board.getId(),
                        anotherOwner.getId()
                )
        );
    }

    @Test
    void shouldFindOnlyPublishedCustomBoards() {

        Player owner = createPlayer();

        String marker = UUID.randomUUID().toString();

        Board published = createBoard(
                owner,
                marker + " Published",
                GridType.SQUARE
        );

        Board hidden = createBoard(
                owner,
                marker + " Hidden",
                GridType.HEXAGONAL
        );

        hidden.hide();

        entityManager.flush();

        Page<Board> result = boardRepository
                .findAllByBoardTypeAndStatusAndNameContainingIgnoreCaseOrderByCreatedAtDescIdAsc(
                        BoardType.CUSTOM,
                        BoardStatus.PUBLISHED,
                        marker,
                        PageRequest.of(0, 20)
                );

        assertEquals(
                1L,
                result.getTotalElements()
        );

        assertEquals(
                published.getId(),
                result.getContent().getFirst().getId()
        );
    }

    @Test
    void shouldReturnPaginatedPublishedBoards() {

        Player owner = createPlayer();

        for (int i = 0; i < 5; i++) {

            createBoard(
                    owner,
                    "Board " + i,
                    GridType.SQUARE
            );
        }

        Page<Board> result = boardRepository
                .findAllByBoardTypeAndStatusOrderByCreatedAtDescIdAsc(
                        BoardType.CUSTOM,
                        BoardStatus.PUBLISHED,
                        PageRequest.of(0, 2)
                );

        assertEquals(2, result.getNumberOfElements());

        assertTrue(result.getTotalElements() >= 5L);

        assertTrue(result.hasNext());

        assertTrue(
                result.getContent().stream()
                        .allMatch(Board::isCustom)
        );

        assertTrue(
                result.getContent().stream()
                        .allMatch(Board::isPublished)
        );
    }

    @Test
    void shouldSearchBoardNameIgnoringCase() {

        Player owner = createPlayer();

        String marker = UUID.randomUUID().toString();

        Board expected = createBoard(
                owner,
                marker + " Hexagon",
                GridType.HEXAGONAL
        );

        Page<Board> result = boardRepository
                .findAllByBoardTypeAndStatusAndNameContainingIgnoreCaseOrderByCreatedAtDescIdAsc(
                        BoardType.CUSTOM,
                        BoardStatus.PUBLISHED,
                        marker.toUpperCase(
                                java.util.Locale.ROOT
                        ) + " HEX",
                        PageRequest.of(0, 20)
                );

        assertEquals(1L, result.getTotalElements());

        assertEquals(
                expected.getId(),
                result.getContent().getFirst().getId()
        );
    }

    @Test
    void shouldPersistHiddenAndPublishedStatuses() {

        Player owner = createPlayer();

        Board board = createBoard(
                owner,
                "Custom Board",
                GridType.SQUARE
        );

        String id = board.getId();

        board.hide();

        entityManager.flush();
        entityManager.clear();

        Board hidden = boardRepository.findById(id)
                .orElseThrow();

        assertEquals(
                BoardStatus.HIDDEN,
                hidden.getStatus()
        );

        hidden.publish();

        entityManager.flush();
        entityManager.clear();

        Board published = boardRepository.findById(id)
                .orElseThrow();

        assertEquals(
                BoardStatus.PUBLISHED,
                published.getStatus()
        );
    }

    @Test
    void shouldRejectHidingStandardBoard() {

        Board board = boardRepository
                .findById("square-4")
                .orElseThrow();

        assertThrows(
                IllegalStateException.class,
                board::hide
        );

        assertEquals(
                BoardStatus.PUBLISHED,
                board.getStatus()
        );
    }

    private Player createPlayer() {

        return playerRepository.saveAndFlush(
                new Player(
                        UUID.randomUUID().toString(),
                        "TestPlayer"
                )
        );
    }

    private Board createBoard(
            Player owner,
            String name,
            GridType gridType
    ) {

        return boardRepository.saveAndFlush(
                new Board(
                        UUID.randomUUID().toString(),
                        owner,
                        name,
                        gridType
                )
        );
    }
}