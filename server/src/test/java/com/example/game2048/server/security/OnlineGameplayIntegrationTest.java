package com.example.game2048.server.security;

import com.example.game2048.server.service.PlayerService;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.auth.jwt.secret=AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8=")
@ActiveProfiles("test")
class OnlineGameplayIntegrationTest {
    private static final String BOARDS = "/api/v1/boards";
    @Autowired private WebApplicationContext context;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlayerService players;
    @Autowired private AccessTokenService tokens;
    private MockMvc mvc;
    private UUID owner;
    private UUID other;
    private String boardId;
    private String name;
    private String ownerHeader;
    private String otherHeader;
    private boolean testDatabase;

    @BeforeEach
    void setUp() {
        assertEquals("game2048_test", jdbc.queryForObject("SELECT current_database()", String.class));
        testDatabase = true;
        boardId = UUID.randomUUID().toString();
        name = "Online " + UUID.randomUUID();
        owner = players.getOrCreatePlayer("online-owner-" + UUID.randomUUID()).id();
        other = players.getOrCreatePlayer("online-other-" + UUID.randomUUID()).id();
        ownerHeader = "Bearer " + tokens.issue(owner).accessToken();
        otherHeader = "Bearer " + tokens.issue(other).accessToken();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @AfterEach
    void cleanUp() {
        if (!testDatabase) return;
        if (boardId != null) {
            jdbc.update("DELETE FROM leaderboard_entries WHERE board_id = ?", boardId);
            jdbc.update("DELETE FROM boards WHERE id = ?", boardId);
        }
        if (owner != null) jdbc.update("DELETE FROM players WHERE id = ?", owner);
        if (other != null) jdbc.update("DELETE FROM players WHERE id = ?", other);
    }

    private String publishBody() {
        String cells = IntStream.range(0, 3).boxed()
                .flatMap(x -> IntStream.range(0, 3).mapToObj(y -> "{\"x\":" + x + ",\"y\":" + y + "}"))
                .collect(Collectors.joining(","));
        return "{\"id\":\"" + boardId + "\",\"name\":\"" + name + "\",\"gridType\":\"SQUARE\",\"cells\":[" + cells + "]}";
    }

    private void publish() throws Exception {
        mvc.perform(post(BOARDS).header("Authorization", ownerHeader).contentType("application/json").content(publishBody()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(boardId))
                .andExpect(jsonPath("$.ownerId").value(owner.toString())).andExpect(jsonPath("$.cellCount").value(9));
    }

    @Test
    void ownerPublishesGuestBrowsesAndDownloadsThenOwnerHidesAndRepublishes() throws Exception {
        mvc.perform(post(BOARDS).contentType("application/json").content(publishBody())).andExpect(status().isUnauthorized());
        publish();
        mvc.perform(get(BOARDS + "/my").header("Authorization", ownerHeader))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(boardId));
        mvc.perform(get(BOARDS + "/my").header("Authorization", otherHeader))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(BOARDS).param("search", name).param("page", "0").param("size", "20"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(boardId));
        mvc.perform(get(BOARDS + "/" + boardId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.cells.length()").value(9));
        mvc.perform(post(BOARDS + "/" + boardId + "/hide").header("Authorization", otherHeader))
                .andExpect(status().isForbidden());
        mvc.perform(post(BOARDS + "/" + boardId + "/hide").header("Authorization", ownerHeader))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("HIDDEN"));
        mvc.perform(get(BOARDS + "/" + boardId)).andExpect(status().isNotFound());
        mvc.perform(get(BOARDS).param("search", name)).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(post(BOARDS + "/" + boardId + "/publish").header("Authorization", ownerHeader))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
        mvc.perform(get(BOARDS + "/" + boardId)).andExpect(status().isOk());
    }

    private void submit(String authorization, long score) throws Exception {
        mvc.perform(post(BOARDS + "/" + boardId + "/leaderboard").header("Authorization", authorization)
                .contentType("application/json").content("{\"score\":" + score + "}"))
                .andExpect(status().isOk());
    }

    @Test
    void authenticatedResultsKeepBestAndPersonalRankAndHiddenBoardRejectsNewScore() throws Exception {
        publish();
        String endpoint = BOARDS + "/" + boardId + "/leaderboard";
        mvc.perform(post(endpoint).contentType("application/json").content("{\"score\":100}"))
                .andExpect(status().isUnauthorized());
        submit(ownerHeader, 512);
        submit(ownerHeader, 128);
        submit(otherHeader, 1024);
        mvc.perform(get(endpoint)).andExpect(status().isOk()).andExpect(jsonPath("$.totalPlayers").value(2))
                .andExpect(jsonPath("$.topEntries[0].playerId").value(other.toString()))
                .andExpect(jsonPath("$.topEntries[1].bestScore").value(512))
                .andExpect(jsonPath("$.currentPlayerEntry").value(org.hamcrest.Matchers.nullValue()));
        mvc.perform(get(endpoint).header("Authorization", ownerHeader)).andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPlayerEntry.position").value(2))
                .andExpect(jsonPath("$.currentPlayerEntry.bestScore").value(512));
        mvc.perform(post(BOARDS + "/" + boardId + "/hide").header("Authorization", ownerHeader)).andExpect(status().isOk());
        mvc.perform(post(endpoint).header("Authorization", ownerHeader).contentType("application/json").content("{\"score\":2048}"))
                .andExpect(status().isConflict());
        mvc.perform(get(endpoint)).andExpect(status().isNotFound());
        mvc.perform(post(BOARDS + "/" + boardId + "/publish").header("Authorization", ownerHeader)).andExpect(status().isOk());
        mvc.perform(get(endpoint).header("Authorization", ownerHeader)).andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPlayerEntry.bestScore").value(512));
    }
}
