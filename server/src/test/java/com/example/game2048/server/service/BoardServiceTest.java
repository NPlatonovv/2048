package com.example.game2048.server.service;

import java.util.*;
import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import com.example.game2048.server.dto.request.PublishBoardRequest;
import com.example.game2048.server.entity.*;
import com.example.game2048.server.exception.*;
import com.example.game2048.server.mapper.BoardMapper;
import com.example.game2048.server.repository.*;
import com.example.game2048.server.validation.BoardGeometryValidator;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BoardServiceTest {
    private final BoardRepository boards = mock(BoardRepository.class);
    private final BoardCellRepository cells = mock(BoardCellRepository.class);
    private final PlayerRepository players = mock(PlayerRepository.class);
    private final Validator validator = mock(Validator.class);
    private final EntityManager em = mock(EntityManager.class);
    private final BoardService service = new BoardService(boards, cells, players,
            new BoardMapper(), new BoardGeometryValidator(), validator, em);

    @Test void rejectsInvalidPagination() {
        assertThrows(InvalidRequestException.class, () -> service.browseBoards(null, -1, 10));
        assertThrows(InvalidRequestException.class, () -> service.browseBoards(null, 0, 51));
        assertThrows(InvalidRequestException.class, () -> service.browseBoards(null, Integer.MAX_VALUE, 50));
        verifyNoInteractions(boards, cells);
    }
    @Test void rejectsLongSearch() {
        assertThrows(InvalidRequestException.class, () -> service.browseBoards("a".repeat(51), 0, 10));
        verifyNoInteractions(boards, cells);
    }
    @Test void emptyCatalogDoesNotQueryCells() {
        when(boards.findAllByBoardTypeAndStatusOrderByCreatedAtDescIdAsc(BoardType.CUSTOM,
                BoardStatus.PUBLISHED, PageRequest.of(0, 10))).thenReturn(Page.empty(PageRequest.of(0, 10)));
        assertTrue(service.browseBoards("  ", 0, 10).items().isEmpty());
        verifyNoInteractions(cells);
    }
    @Test
    void standardCatalogLoadsCellsInOneBatch() {

        Board first = mock(Board.class);
        Board second = mock(Board.class);

        when(first.getId()).thenReturn("square-3");
        when(second.getId()).thenReturn("square-4");

        when(boards.findAllByBoardTypeOrderByIdAsc(
                BoardType.STANDARD
        )).thenReturn(List.of(first, second));

        List<BoardCell> boardCells = List.of(
                new BoardCell(first, 1, 1),
                new BoardCell(second, 2, 2)
        );

        when(cells.findAllById_BoardIdIn(
                List.of("square-3", "square-4")
        )).thenReturn(boardCells);

        var result = service.getStandardBoards();

        assertEquals(1, result.get(0).cellCount());
        assertEquals(2, result.get(1).cells().getFirst().x());

        verify(cells).findAllById_BoardIdIn(
                List.of("square-3", "square-4")
        );

        verifyNoMoreInteractions(cells);
    }
    @Test void rejectsMissingPublication() {
        assertThrows(InvalidRequestException.class, () -> service.publishBoard(UUID.randomUUID(), null));
        verifyNoInteractions(boards, cells, players, em);
    }
    @Test void rejectsMissingBoard() {
        when(boards.findById("missing")).thenReturn(Optional.empty());
        assertThrows(BoardNotFoundException.class, () -> service.getBoard("missing", null));
        verifyNoInteractions(cells);
    }
}
