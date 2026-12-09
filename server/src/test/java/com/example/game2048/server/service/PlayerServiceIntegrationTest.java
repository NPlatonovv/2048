package com.example.game2048.server.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import com.example.game2048.server.dto.request.UpdateNicknameRequest;
import com.example.game2048.server.dto.response.PlayerResponse;
import com.example.game2048.server.exception.PlayerNotFoundException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class PlayerServiceIntegrationTest {

    @Autowired
    private PlayerService service;

    @Autowired
    private JdbcTemplate jdbc;

    private String subject;

    @BeforeEach
    void setUp() {
        assertEquals("game2048_test", jdbc.queryForObject("SELECT current_database()", String.class));
        subject = "test-player-service-" + UUID.randomUUID();
    }

    @AfterEach
    void cleanUp() {
        if (subject != null) {
            jdbc.update("DELETE FROM players WHERE google_subject = ? OR google_subject = ?",
                    subject, subject + "-other");
        }
    }

    @Test
    void shouldRegisterAndLoadProfile() {
        PlayerResponse player = service.getOrCreatePlayer(subject);
        assertNotNull(player.id());
        assertNotNull(player.createdAt());
        assertTrue(player.nickname().matches("Player_[0-9a-f]{12}"));
        assertEquals(player, service.getProfile(player.id()));
        assertEquals(1L, countPlayers());
    }

    @Test
    void shouldPreserveAccountAndNicknameAfterRepeatedLogin() {
        PlayerResponse first = service.getOrCreatePlayer(subject);
        service.updateNickname(first.id(), new UpdateNicknameRequest("  HexMaster  "));
        PlayerResponse second = service.getOrCreatePlayer(subject);

        assertEquals(first.id(), second.id());
        assertEquals(first.createdAt(), second.createdAt());
        assertEquals("HexMaster", second.nickname());
        assertEquals(1L, countPlayers());
    }

    @Test
    void shouldPersistNicknameAndKeepCreationTime() {
        PlayerResponse player = service.getOrCreatePlayer(subject);
        PlayerResponse updated = service.updateNickname(player.id(), new UpdateNicknameRequest("New Name"));
        assertEquals(player.createdAt(), updated.createdAt());
        assertEquals(updated, service.getProfile(player.id()));
        assertEquals("New Name", updated.nickname());
    }

    @Test
    void shouldNotChangeTimestampWhenNicknameIsUnchanged() {
        PlayerResponse player = service.getOrCreatePlayer(subject);
        var before = jdbc.queryForObject("SELECT updated_at FROM players WHERE id = ?",
                java.time.OffsetDateTime.class, player.id());
        service.updateNickname(player.id(), new UpdateNicknameRequest(player.nickname()));
        var after = jdbc.queryForObject("SELECT updated_at FROM players WHERE id = ?",
                java.time.OffsetDateTime.class, player.id());
        assertEquals(before, after);
    }

    @Test
    void shouldKeepDifferentGoogleAccountsSeparate() {
        PlayerResponse first = service.getOrCreatePlayer(subject);
        PlayerResponse second = service.getOrCreatePlayer(subject + "-other");
        assertNotEquals(first.id(), second.id());
    }

    @Test
    void shouldRejectUnknownPlayer() {
        assertThrows(PlayerNotFoundException.class, () -> service.getProfile(UUID.randomUUID()));
    }

    @Test
    void shouldCreateOnlyOneAccountDuringConcurrentRegistration() throws Exception {
        int workers = 4;
        var executor = Executors.newFixedThreadPool(workers);
        var ready = new CountDownLatch(workers);
        var start = new CountDownLatch(1);
        List<Future<PlayerResponse>> results = new ArrayList<>();

        try {
            for (int i = 0; i < workers; i++) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Registration start timed out");
                    }
                    return service.getOrCreatePlayer(subject);
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            PlayerResponse first = results.getFirst().get(30, TimeUnit.SECONDS);
            for (Future<PlayerResponse> result : results) {
                assertEquals(first, result.get(30, TimeUnit.SECONDS));
            }
            assertEquals(1L, countPlayers());
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));
        }
    }

    private long countPlayers() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM players WHERE google_subject = ?",
                Long.class, subject);
    }
}
