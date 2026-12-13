package com.example.game2048.server.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AuthMaintenance {
    private final JdbcTemplate jdbc;
    public AuthMaintenance(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Scheduled(initialDelayString = "${app.auth.cleanup.initial-delay-ms:60000}",
            fixedDelayString = "${app.auth.cleanup.delay-ms:60000}")
    public void cleanExpired() {
        jdbc.update("""
                DELETE FROM refresh_sessions WHERE id IN (SELECT id FROM refresh_sessions
                WHERE expires_at <= clock_timestamp() ORDER BY expires_at LIMIT 1000 FOR UPDATE SKIP LOCKED)
                """);
        jdbc.update("""
                DELETE FROM auth_login_challenges WHERE nonce_hash IN (SELECT nonce_hash FROM auth_login_challenges
                WHERE expires_at <= clock_timestamp() ORDER BY expires_at LIMIT 1000 FOR UPDATE SKIP LOCKED)
                """);
        jdbc.update("""
                DELETE FROM refresh_used_tokens WHERE token_hash IN (SELECT token_hash FROM refresh_used_tokens
                WHERE used_at < clock_timestamp() - INTERVAL '30 days' ORDER BY used_at LIMIT 1000 FOR UPDATE SKIP LOCKED)
                """);
    }
}
