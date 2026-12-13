package com.example.game2048.server.security;

import com.example.game2048.server.dto.response.AuthResponse;
import com.example.game2048.server.exception.InvalidRefreshTokenException;
import com.example.game2048.server.service.PlayerService;
import com.example.game2048.server.service.RefreshSessionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "app.auth.jwt.secret=AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8=")
@ActiveProfiles("test")
class RefreshConcurrencyIntegrationTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlayerService players;
    @Autowired private RefreshSessionService sessions;
    @Autowired private AccessTokenService access;
    private UUID playerId;

    @BeforeEach
    void setUp() {
        assertEquals("game2048_test", jdbc.queryForObject("SELECT current_database()", String.class));
        playerId = players.getOrCreatePlayer("test-refresh-race-" + UUID.randomUUID()).id();
    }

    @AfterEach
    void cleanup() {
        if (playerId != null) jdbc.update("DELETE FROM players WHERE id = ?", playerId);
    }

    @Test
    void concurrentReplayRevokesSessionAfterOneWinner() throws Exception {
        AuthResponse initial = sessions.create(playerId);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        Callable<AuthResponse> rotate = () -> {
            ready.countDown();
            if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Start timeout");
            try { return sessions.rotate(initial.refreshToken()); }
            catch (InvalidRefreshTokenException ex) { return null; }
        };
        var executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(rotate);
            var second = executor.submit(rotate);
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            var a = first.get(15, TimeUnit.SECONDS);
            var b = second.get(15, TimeUnit.SECONDS);
            assertTrue((a == null) != (b == null));
            var winner = a != null ? a : b;
            assertEquals(playerId, access.verify(winner.accessToken()));
            assertFalse(sessions.isActive(access.verifyClaims(winner.accessToken()).sessionId(), playerId));
            assertNotEquals(initial.refreshToken(), winner.refreshToken());
            assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM refresh_sessions WHERE player_id = ?", Long.class, playerId));
            assertThrows(InvalidRefreshTokenException.class, () -> sessions.rotate(initial.refreshToken()));
            assertThrows(InvalidRefreshTokenException.class, () -> sessions.rotate(winner.refreshToken()));
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(15, TimeUnit.SECONDS));
        }
    }

    @Test
    void revokedSessionCannotRenewAndBindingIsInactive() {
        var initial = sessions.create(playerId);
        sessions.revoke(initial.refreshToken());
        assertThrows(InvalidRefreshTokenException.class, () -> sessions.rotate(initial.refreshToken()));
        assertEquals(playerId, access.verify(initial.accessToken()));
        assertFalse(sessions.isActive(access.verifyClaims(initial.accessToken()).sessionId(), playerId));
        assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM refresh_sessions WHERE player_id = ?", Long.class, playerId));
    }
}
