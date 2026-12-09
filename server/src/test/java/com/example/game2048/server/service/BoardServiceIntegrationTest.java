package com.example.game2048.server.service;

import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import com.example.game2048.server.dto.request.*;
import com.example.game2048.server.entity.*;
import com.example.game2048.server.exception.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class BoardServiceIntegrationTest {
    @Autowired BoardService service;
    @Autowired PlayerService players;
    @Autowired JdbcTemplate jdbc;
    private String subject;
    private UUID owner, other;
    private String id;

    @BeforeEach
    void setup() {
        assertEquals("game2048_test", jdbc.queryForObject("SELECT current_database()", String.class));
        subject = "test-board-service-" + UUID.randomUUID();
        id = UUID.randomUUID().toString();
        owner = players.getOrCreatePlayer(subject).id();
        other = players.getOrCreatePlayer(subject + "-other").id();
    }

    @AfterEach
    void cleanup() {
        if (subject == null) return;
        jdbc.update("DELETE FROM boards WHERE id = ? AND owner_id IN (SELECT id FROM players WHERE google_subject IN (?, ?))", id, subject, subject + "-other");
        jdbc.update("DELETE FROM players WHERE google_subject IN (?, ?)", subject, subject + "-other");
    }

    private PublishBoardRequest request(int size) {
        List<CellRequest> cells = new ArrayList<>();
        for (int x = 0; x < size; x++) for (int y = 0; y < size; y++) cells.add(new CellRequest(x, y));
        return new PublishBoardRequest(id, "Board " + id, GridType.SQUARE, cells);
    }

    @Test void standardBoardsArePublic() {
        assertEquals(7, service.getStandardBoards().size());
        assertEquals(16, service.getBoard("square-4", null).cellCount());
    }

    @Test void publishesMaximumSquareAndLoadsGeometry() {
        var result = service.publishBoard(owner, request(9));
        assertEquals(81, result.cellCount());
        assertEquals(owner, result.ownerId());
        assertEquals(result, service.getBoard(id, null));
    }

    @Test void publishesMaximumHexagon() {
        List<CellRequest> cells = new ArrayList<>();
        for (int x = -4; x <= 4; x++) for (int y = -4; y <= 4; y++)
            if (Math.abs(x + y) <= 4) cells.add(new CellRequest(x, y));
        assertEquals(61, service.publishBoard(owner, new PublishBoardRequest(id, "Hex", GridType.HEXAGONAL, cells)).cellCount());
    }

    @Test void hideAndRepublishPreserveGeometry() {
        var initial = service.publishBoard(owner, request(3));
        assertEquals(BoardStatus.HIDDEN, service.hideBoard(owner, id).status());
        assertThrows(BoardNotFoundException.class, () -> service.getBoard(id, null));
        assertThrows(BoardNotFoundException.class, () -> service.getBoard(id, other));
        assertEquals(BoardStatus.HIDDEN, service.getBoard(id, owner).status());
        var again = service.republishBoard(owner, id);
        assertEquals(BoardStatus.PUBLISHED, again.status());
        assertEquals(initial.cells(), again.cells());
        assertEquals(initial.createdAt(), again.createdAt());
    }

    @Test void onlyOwnerCanChangeStatus() {
        service.publishBoard(owner, request(3));
        assertThrows(BoardAccessDeniedException.class, () -> service.hideBoard(other, id));
        assertThrows(BoardAccessDeniedException.class, () -> service.republishBoard(other, id));
        assertThrows(BoardAccessDeniedException.class, () -> service.hideBoard(owner, "square-4"));
    }

    @Test void myBoardsIncludesHiddenButNotOtherOwners() {
        service.publishBoard(owner, request(3));
        service.hideBoard(owner, id);
        assertEquals(List.of(id), service.getMyBoards(owner).stream().map(b -> b.id()).toList());
        assertTrue(service.getMyBoards(other).isEmpty());
    }

    @Test void browseSearchIsCaseInsensitiveAndExcludesHidden() {
        service.publishBoard(owner, request(3));
        var page = service.browseBoards(id.toUpperCase(Locale.ROOT), 0, 1);
        assertEquals(1, page.totalElements());
        assertEquals(id, page.items().getFirst().id());
        assertEquals(9, page.items().getFirst().cells().size());
        assertTrue(service.browseBoards(id, 1, 1).items().isEmpty());
        service.hideBoard(owner, id);
        assertTrue(service.browseBoards(id, 0, 10).items().isEmpty());
    }

    @Test void repeatPublicationDoesNotChangeOrUnhideBoard() {
        service.publishBoard(owner, request(3));
        service.hideBoard(owner, id);
        var hidden = service.getBoard(id, owner);
        assertEquals(hidden, service.publishBoard(owner, request(3)));
        assertThrows(BoardConflictException.class, () -> service.publishBoard(owner, request(4)));
        assertThrows(BoardAccessDeniedException.class, () -> service.publishBoard(other, request(3)));
        assertEquals(9, service.getBoard(id, owner).cellCount());
    }

    @Test void invalidGeometryDoesNotCreateBoard() {
        var invalid = new PublishBoardRequest(id, "Invalid", GridType.SQUARE,
                List.of(new CellRequest(0,0), new CellRequest(0,1), new CellRequest(0,2),
                new CellRequest(0,3), new CellRequest(0,4), new CellRequest(0,5), new CellRequest(8,8)));
        assertThrows(InvalidRequestException.class, () -> service.publishBoard(owner, invalid));
        assertThrows(BoardNotFoundException.class, () -> service.getBoard(id, owner));
    }

    @Test void unknownOwnerIsRejected() {
        assertThrows(PlayerNotFoundException.class, () -> service.publishBoard(UUID.randomUUID(), request(3)));
    }

    @Test void concurrentPublicationCreatesOneDefinition() throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            Callable<Integer> job = () -> { if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException();
                return service.publishBoard(owner, request(9)).cellCount(); };
            var first = executor.submit(job);
            var second = executor.submit(job);
            start.countDown();
            assertEquals(81, first.get(30, TimeUnit.SECONDS));
            assertEquals(81, second.get(30, TimeUnit.SECONDS));
            assertEquals(81L, jdbc.queryForObject("SELECT COUNT(*) FROM board_cells WHERE board_id = ?", Long.class, id));
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));
        }
    }
}
