package com.example.game2048.server.integration;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.Principal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import com.example.game2048.server.service.PlayerService;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ApiIntegrationTest {
    private static final String BOARDS = "/api/v1/boards";
    private static final String ME = "/api/v1/players/me";

    @Autowired private WebApplicationContext context;
    @Autowired private PlayerService players;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TransactionTemplate transactions;
    @LocalServerPort private int port;

    private final List<UUID> createdPlayers = new ArrayList<>();
    private MockMvc mvc;
    private UUID owner;
    private UUID other;
    private String boardId;
    private String marker;

    @BeforeEach
    void setUp() {
        assertEquals("game2048_test", jdbc.queryForObject("SELECT current_database()", String.class));
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        owner = createPlayer();
        other = createPlayer();
        boardId = UUID.randomUUID().toString();
        marker = "Api " + UUID.randomUUID();
    }

    @AfterEach
    void cleanUp() {
        if (createdPlayers.isEmpty()) return;
        transactions.executeWithoutResult(status -> {
            for (UUID id : createdPlayers) {
                jdbc.update("DELETE FROM leaderboard_entries WHERE player_id = ?", id);
            }
            for (UUID id : createdPlayers) {
                jdbc.update("DELETE FROM boards WHERE owner_id = ?", id);
            }
            for (UUID id : createdPlayers) {
                jdbc.update("DELETE FROM players WHERE id = ?", id);
            }
        });
    }

    @Test
    void standardBoardsAndGeometryArePublic() throws Exception {
        mvc.perform(get(BOARDS + "/standard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[?(@.id == 'square-4')].cellCount").value(org.hamcrest.Matchers.contains(16)))
                .andExpect(jsonPath("$[?(@.id == 'hex-37')].cellCount").value(org.hamcrest.Matchers.contains(37)));
        assertEquals(149L, jdbc.queryForObject("""
                SELECT count(*) FROM board_cells c JOIN boards b ON b.id = c.board_id
                WHERE b.board_type = 'STANDARD'
                """, Long.class));
        mvc.perform(get(BOARDS + "/square-4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cells.length()").value(16))
                .andExpect(jsonPath("$.boardType").value("STANDARD"));
    }

    @Test
    void profileUpdatePersistsAcrossRequests() throws Exception {
        mvc.perform(get(ME).principal(auth(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(owner.toString()))
                .andExpect(jsonPath("$.googleSubject").doesNotExist());
        mvc.perform(patch(ME + "/nickname").principal(auth(owner))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nickname\":\"  Api Player  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("Api Player"));
        mvc.perform(get(ME).principal(auth(owner)))
                .andExpect(jsonPath("$.nickname").value("Api Player"));
        assertEquals("Api Player", jdbc.queryForObject("SELECT nickname FROM players WHERE id = ?", String.class, owner));
    }

    @Test
    void publishesMaximumSquareAndDownloadsExactGeometry() throws Exception {
        publish(owner, boardId, marker, "SQUARE", square(9))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cellCount").value(81))
                .andExpect(jsonPath("$.ownerId").value(owner.toString()));
        mvc.perform(get(BOARDS + "/" + boardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cells.length()").value(81))
                .andExpect(jsonPath("$.cells[0].x").value(0))
                .andExpect(jsonPath("$.cells[80].x").value(8))
                .andExpect(jsonPath("$.cells[80].y").value(8));
        assertEquals(81L, countCells(boardId));
    }

    @Test
    void publishesMaximumHexagon() throws Exception {
        publish(owner, boardId, marker, "HEXAGONAL", hexagon())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cellCount").value(61));
        mvc.perform(get(BOARDS + "/" + boardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gridType").value("HEXAGONAL"))
                .andExpect(jsonPath("$.cells.length()").value(61));
        assertEquals(61L, countCells(boardId));
    }

    @Test
    void catalogSearchPaginationAndVisibility() throws Exception {
        String second = UUID.randomUUID().toString();
        publish(owner, boardId, marker + " A", "SQUARE", square(3)).andExpect(status().isOk());
        publish(other, second, marker + " B", "SQUARE", square(3)).andExpect(status().isOk());
        String search = marker.toUpperCase(Locale.ROOT);
        for (int page = 0; page < 2; page++) {
            mvc.perform(get(BOARDS).param("search", search).param("size", "1").param("page", String.valueOf(page)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.totalElements").value(2))
                    .andExpect(jsonPath("$.totalPages").value(2));
        }
        changeStatus(owner, boardId, "hide").andExpect(status().isOk());
        mvc.perform(get(BOARDS).param("search", search))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(second));
        mvc.perform(get(BOARDS + "/my").principal(auth(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(boardId))
                .andExpect(jsonPath("$[0].status").value("HIDDEN"));
    }

    @Test
    void onlyOwnerMayHideAndRepublish() throws Exception {
        publishSmall();
        changeStatus(other, boardId, "hide").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("BOARD_ACCESS_DENIED"));
        changeStatus(owner, boardId, "hide").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIDDEN"));
        mvc.perform(get(BOARDS + "/" + boardId)).andExpect(status().isNotFound());
        mvc.perform(get(BOARDS + "/" + boardId).principal(auth(other))).andExpect(status().isNotFound());
        mvc.perform(get(BOARDS + "/" + boardId).principal(auth(owner))).andExpect(status().isOk());
        changeStatus(other, boardId, "publish").andExpect(status().isForbidden());
        changeStatus(owner, boardId, "publish").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
        mvc.perform(get(BOARDS + "/" + boardId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.cells.length()").value(9));
        assertEquals(9L, countCells(boardId));
    }

    @Test
    void repeatPublicationDoesNotOverwriteOrUnhide() throws Exception {
        publishSmall();
        changeStatus(owner, boardId, "hide").andExpect(status().isOk());
        publish(owner, boardId, marker, "SQUARE", square(3))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("HIDDEN"));
        publish(owner, boardId, marker, "SQUARE", square(4))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("BOARD_CONFLICT"));
        publish(other, boardId, marker, "SQUARE", square(3))
                .andExpect(status().isForbidden());
        assertEquals(9L, countCells(boardId));
        assertEquals("HIDDEN", jdbc.queryForObject("SELECT status FROM boards WHERE id = ?", String.class, boardId));
    }

    @Test
    void rejectsInvalidGeometryAndNestedDtoWithoutWritingBoard() throws Exception {
        String disconnected = "[{\"x\":0,\"y\":0},{\"x\":1,\"y\":0},{\"x\":2,\"y\":0},"
                + "{\"x\":3,\"y\":0},{\"x\":4,\"y\":0},{\"x\":5,\"y\":0},{\"x\":8,\"y\":8}]";
        publish(owner, boardId, marker, "SQUARE", disconnected)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        publish(owner, boardId, marker, "SQUARE", square(3).replaceFirst(",\"y\":0", ""))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("cells[0].y"));
        assertEquals(0L, jdbc.queryForObject("SELECT count(*) FROM boards WHERE id = ?", Long.class, boardId));
        assertEquals(0L, countCells(boardId));
    }

    @Test
    void leaderboardKeepsBestAndReturnsPersonalPosition() throws Exception {
        publishSmall();
        submit(owner, boardId, 512).andExpect(status().isOk());
        var before = jdbc.queryForObject("SELECT achieved_at::text FROM leaderboard_entries WHERE player_id = ? AND board_id = ?", String.class, owner, boardId);
        submit(owner, boardId, 128).andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPlayerEntry.bestScore").value(512));
        submit(owner, boardId, 512).andExpect(status().isOk());
        assertEquals(before, jdbc.queryForObject("SELECT achieved_at::text FROM leaderboard_entries WHERE player_id = ? AND board_id = ?", String.class, owner, boardId));
        submit(other, boardId, 1024).andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPlayerEntry.position").value(1));
        mvc.perform(get(ranking(boardId)).principal(auth(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.currentPlayerEntry.position").value(2))
                .andExpect(jsonPath("$.topEntries[0].playerId").value(other.toString()));
        mvc.perform(get(ranking(boardId))).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPlayers").value(2))
                .andExpect(jsonPath("$.currentPlayerEntry").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void leaderboardReturnsTopTenAndPositionOutsideTopTen() throws Exception {
        publishSmall();
        submit(owner, boardId, 1).andExpect(status().isOk());
        for (int i = 1; i <= 11; i++) {
            submit(createPlayer(), boardId, 100L * i).andExpect(status().isOk());
        }
        mvc.perform(get(ranking(boardId)).principal(auth(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.topEntries.length()").value(10))
                .andExpect(jsonPath("$.topEntries[0].bestScore").value(1100))
                .andExpect(jsonPath("$.topEntries[9].bestScore").value(200))
                .andExpect(jsonPath("$.currentPlayerEntry.position").value(12))
                .andExpect(jsonPath("$.totalPlayers").value(12));
    }

    @Test
    void hiddenBoardPreservesRankingAndRejectsNewScores() throws Exception {
        publishSmall();
        submit(owner, boardId, 256).andExpect(status().isOk());
        changeStatus(owner, boardId, "hide").andExpect(status().isOk());
        submit(owner, boardId, 1024).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOARD_CONFLICT"));
        submit(other, boardId, 1024).andExpect(status().isNotFound());
        mvc.perform(get(ranking(boardId))).andExpect(status().isNotFound());
        mvc.perform(get(ranking(boardId)).principal(auth(owner))).andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPlayerEntry.bestScore").value(256));
        changeStatus(owner, boardId, "publish").andExpect(status().isOk());
        mvc.perform(get(ranking(boardId))).andExpect(status().isOk())
                .andExpect(jsonPath("$.topEntries[0].bestScore").value(256))
                .andExpect(jsonPath("$.totalPlayers").value(1));
    }

    @Test
    void validationAndErrorContractUseRealMvcConfiguration() throws Exception {
        mvc.perform(get(BOARDS).param("page", "-1")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        mvc.perform(get(BOARDS).param("page", "abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
        mvc.perform(get(BOARDS + "/" + boardId)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BOARD_NOT_FOUND"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value(BOARDS + "/" + boardId))
                .andExpect(jsonPath("$.fieldErrors.length()").value(0));
        mvc.perform(patch(ME + "/nickname").principal(auth(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(patch(ME + "/nickname").principal(auth(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("MALFORMED_JSON"));
    }

    @Test
    void allProtectedEndpointsRejectAnonymousRequests() throws Exception {
        var requests = List.of(get(ME), patch(ME + "/nickname"), get(BOARDS + "/my"), post(BOARDS),
                post(BOARDS + "/" + boardId + "/hide"), post(BOARDS + "/" + boardId + "/publish"), post(ranking(boardId)));
        for (var request : requests) {
            mvc.perform(request.header("X-Player-Id", owner.toString()).header("Authorization", "Bearer fake-token"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
                    .andExpect(header().string("WWW-Authenticate", "Bearer"));
        }
    }

    @Test
    void realHttpServerExposesPublicApiButRejectsForgedIdentity() throws Exception {
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            var publicResponse = client.send(HttpRequest.newBuilder(uri(BOARDS + "/square-4"))
                    .timeout(Duration.ofSeconds(10)).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, publicResponse.statusCode());
            assertTrue(publicResponse.body().matches("(?s).*\"cellCount\"\\s*:\\s*16\\b.*"));
            var denied = client.send(HttpRequest.newBuilder(uri(ME)).timeout(Duration.ofSeconds(10))
                    .header("X-Player-Id", owner.toString()).header("Authorization", "Bearer fake-token")
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(401, denied.statusCode());
            assertTrue(denied.body().contains("AUTHENTICATION_REQUIRED"));
        }
    }

    private UUID createPlayer() {
        UUID id = players.getOrCreatePlayer("test-api-" + UUID.randomUUID()).id();
        createdPlayers.add(id);
        return id;
    }

    private Principal auth(UUID id) { return id::toString; }
    private URI uri(String path) { return URI.create("http://localhost:" + port + path); }
    private String ranking(String id) { return BOARDS + "/" + id + "/leaderboard"; }
    private long countCells(String id) {
        return jdbc.queryForObject("SELECT count(*) FROM board_cells WHERE board_id = ?", Long.class, id);
    }
    private void publishSmall() throws Exception {
        publish(owner, boardId, marker, "SQUARE", square(3)).andExpect(status().isOk());
    }
    private ResultActions publish(UUID player, String id, String name, String grid, String cells) throws Exception {
        String body = """
                {"id":"%s","name":"%s","gridType":"%s","cells":%s}
                """.formatted(id, name, grid, cells);
        return mvc.perform(post(BOARDS).principal(auth(player)).contentType(MediaType.APPLICATION_JSON).content(body));
    }
    private ResultActions changeStatus(UUID player, String id, String operation) throws Exception {
        return mvc.perform(post(BOARDS + "/" + id + "/" + operation).principal(auth(player)));
    }
    private ResultActions submit(UUID player, String id, long score) throws Exception {
        return mvc.perform(post(ranking(id)).principal(auth(player)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"score\":" + score + "}"));
    }
    private String square(int size) {
        List<String> cells = new ArrayList<>();
        for (int x = 0; x < size; x++) for (int y = 0; y < size; y++) cells.add(cell(x, y));
        return "[" + String.join(",", cells) + "]";
    }
    private String hexagon() {
        List<String> cells = new ArrayList<>();
        for (int x = -4; x <= 4; x++) for (int y = -4; y <= 4; y++) {
            if (Math.abs(x + y) <= 4) cells.add(cell(x, y));
        }
        return "[" + String.join(",", cells) + "]";
    }
    private String cell(int x, int y) { return "{\"x\":" + x + ",\"y\":" + y + "}"; }
}
