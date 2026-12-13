package com.example.game2048.server.service;

import com.example.game2048.server.dto.response.AuthResponse;
import com.example.game2048.server.exception.InvalidRefreshTokenException;
import com.example.game2048.server.security.AccessTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import com.example.game2048.server.security.OpaqueToken;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
public class RefreshSessionService {
    private final JdbcTemplate jdbc;
    private final PlayerService players;
    private final AccessTokenService access;
    private final long ttl;

    public RefreshSessionService(JdbcTemplate jdbc, PlayerService players, AccessTokenService access,
            @Value("${app.auth.refresh.ttl-seconds:2592000}") long ttl) {
        if (ttl < 60 || ttl > 7776000) throw new IllegalArgumentException("Invalid refresh lifetime");
        this.jdbc = jdbc;
        this.players = players;
        this.access = access;
        this.ttl = ttl;
    }

    @Transactional
    public AuthResponse create(UUID playerId) {
        var player = players.getProfile(playerId);
        UUID sessionId = UUID.randomUUID();
        var jwt = access.issue(playerId, sessionId);
        String refresh = OpaqueToken.generate();
        Instant now = Instant.now();
        Instant expires = now.plusSeconds(ttl);
        jdbc.update("INSERT INTO refresh_sessions(id, player_id, token_hash, created_at, expires_at) VALUES (?, ?, ?, ?, ?)",
                sessionId, playerId, OpaqueToken.hash(refresh), sqlTime(now), sqlTime(expires));
        return new AuthResponse(jwt.accessToken(), "Bearer", jwt.expiresAt(), player, refresh, expires);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, noRollbackFor = InvalidRefreshTokenException.class)
    public AuthResponse rotate(String token) {
        String oldHash = checkedHash(token);
        var rows = jdbc.query("SELECT id, player_id, expires_at FROM refresh_sessions WHERE token_hash = ? FOR UPDATE",
                (rs, n) -> new SessionRow(rs.getObject("id", UUID.class), rs.getObject("player_id", UUID.class),
                        rs.getObject("expires_at", OffsetDateTime.class).toInstant()), oldHash);
        if (rows.isEmpty()) {
            // A concurrent rotation may have moved this hash into the history.
            // Revocation must commit even though the HTTP response is 401.
            revokeUsedHash(oldHash);
            throw new InvalidRefreshTokenException();
        }
        var row = rows.getFirst();
        Instant now = Instant.now();
        if (!row.expiresAt().isAfter(now)) {
            jdbc.update("DELETE FROM refresh_sessions WHERE id = ?", row.id());
            throw new InvalidRefreshTokenException();
        }
        var player = players.getProfile(row.playerId());
        var jwt = access.issue(row.playerId(), row.id());
        String next = OpaqueToken.generate();
        Instant expires = now.plusSeconds(ttl);
        jdbc.update("INSERT INTO refresh_used_tokens(token_hash, session_id) VALUES (?, ?)", oldHash, row.id());
        jdbc.update("UPDATE refresh_sessions SET token_hash = ?, expires_at = ? WHERE id = ?",
                OpaqueToken.hash(next), sqlTime(expires), row.id());
        return new AuthResponse(jwt.accessToken(), "Bearer", jwt.expiresAt(), player, next, expires);
    }

    @Transactional
    public void revoke(String token) {
        String hash = checkedHash(token);
        if (jdbc.update("DELETE FROM refresh_sessions WHERE token_hash = ?", hash) == 0) {
            revokeUsedHash(hash);
        }
    }

    private void revokeUsedHash(String hash) {
        jdbc.update("DELETE FROM refresh_sessions WHERE id = (SELECT session_id FROM refresh_used_tokens WHERE token_hash = ?)", hash);
    }

    @Transactional(readOnly = true)
    public boolean isActive(UUID sessionId, UUID playerId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM refresh_sessions
                WHERE id = ? AND player_id = ? AND expires_at > clock_timestamp())
                """, Boolean.class, sessionId, playerId));
    }

    private static String checkedHash(String token) {
        if (!OpaqueToken.valid(token)) throw new InvalidRefreshTokenException();
        return OpaqueToken.hash(token);
    }

    private static OffsetDateTime sqlTime(Instant instant) { return instant.atOffset(ZoneOffset.UTC); }
    private record SessionRow(UUID id, UUID playerId, Instant expiresAt) {}
}
