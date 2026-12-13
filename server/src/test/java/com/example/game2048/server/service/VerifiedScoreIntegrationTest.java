package com.example.game2048.server.service;

import com.example.game2048.core.*;
import com.example.game2048.server.dto.request.ScoreProofRequest;
import com.example.game2048.server.dto.request.SubmitScoreRequest;
import com.example.game2048.server.exception.InvalidRequestException;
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
import tools.jackson.databind.ObjectMapper;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.Random;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"app.auth.score.allow-unverified=false", "app.auth.jwt.require-session-binding=true",
        "app.auth.jwt.secret=AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8="})
@ActiveProfiles("test")
class VerifiedScoreIntegrationTest {
    @Autowired private LeaderboardService leaderboard;
    @Autowired private PlayerService players;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private RefreshSessionService sessions;
    @Autowired private WebApplicationContext context;
    @Autowired private ObjectMapper json;
    private UUID player;

    @BeforeEach void setup() {
        assertEquals("game2048_test", jdbc.queryForObject("SELECT current_database()", String.class));
        player = players.getOrCreatePlayer("test-proof-" + UUID.randomUUID()).id();
    }

    @AfterEach void cleanup() {
        if (player != null) {
            jdbc.update("DELETE FROM leaderboard_entries WHERE player_id=?", player);
            jdbc.update("DELETE FROM players WHERE id=?", player);
        }
    }

    private record Run(long score, ScoreProofRequest proof) {}

    private static Run completedRun() {
        long seed = -357812L;
        GameEngine engine = ReplayTrace.newEngine(seed);
        BoardDefinition board = BoardFactory.square(3);
        engine.startNewGame(board);
        Random choices = new Random(7);
        StringBuilder actions = new StringBuilder();
        for (int i = 0; i < 10_000 && engine.getState().getStatus() == GameStatus.ACTIVE; i++) {
            Direction direction = board.getGridType().getDirections().get(choices.nextInt(4));
            if (engine.move(direction)) actions.append(ReplayTrace.moveCode(direction));
        }
        if (engine.getState().getStatus() == GameStatus.VICTORY) {
            assertTrue(engine.finishGame());
            actions.append(ReplayTrace.FINISH);
        }
        assertTrue(engine.getState().getStatus() == GameStatus.GAME_OVER || engine.getState().getStatus() == GameStatus.FINISHED);
        return new Run(engine.getState().getScore(), new ScoreProofRequest(ReplayTrace.VERSION, Long.toString(seed), actions.toString()));
    }

    @Test void acceptsVerifiedCompletedRunAndRejectsChangedScore() {
        Run run = completedRun();
        var response = leaderboard.submitScore(player, "square-3", new SubmitScoreRequest(run.score(), run.proof()));
        assertEquals(run.score(), response.currentPlayerEntry().bestScore());
        assertThrows(InvalidRequestException.class, () -> leaderboard.submitScore(player, "square-3", new SubmitScoreRequest(run.score() + 4, run.proof())));
        assertEquals(run.score(), leaderboard.getLeaderboard("square-3", player).currentPlayerEntry().bestScore());
    }

    @Test void rejectsMissingIncompleteAndIllegalReplayWithoutWriting() {
        assertThrows(InvalidRequestException.class, () -> leaderboard.submitScore(player, "square-3", new SubmitScoreRequest(1024L)));
        assertThrows(InvalidRequestException.class, () -> leaderboard.submitScore(player, "square-3", new SubmitScoreRequest(0L, new ScoreProofRequest(1, "0", ""))));
        assertThrows(InvalidRequestException.class, () -> leaderboard.submitScore(player, "square-3", new SubmitScoreRequest(0L, new ScoreProofRequest(1, "0", "X"))));
        assertThrows(InvalidRequestException.class, () -> leaderboard.submitScore(player, "square-3", new SubmitScoreRequest(0L, new ScoreProofRequest(1, "0", "L".repeat(ReplayTrace.MAX_ACTIONS + 1)))));
        assertNull(leaderboard.getLeaderboard("square-3", player).currentPlayerEntry());
    }
    @Test void strictHttpEndpointRequiresReplayAndChecksSubmittedScore() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        String jwt = sessions.create(player).accessToken();
        Run run = completedRun();
        var request = new SubmitScoreRequest(run.score(), run.proof());
        mvc.perform(post("/api/v1/boards/square-3/leaderboard").header("Authorization", "Bearer " + jwt)
                .contentType("application/json").content(json.writeValueAsString(request)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.currentPlayerEntry.bestScore").value((int) run.score()));
        mvc.perform(post("/api/v1/boards/square-3/leaderboard").header("Authorization", "Bearer " + jwt)
                .contentType("application/json").content("{\"score\":999999996}"))
                .andExpect(status().isBadRequest());
        assertEquals(run.score(), leaderboard.getLeaderboard("square-3", player).currentPlayerEntry().bestScore());
    }
}
