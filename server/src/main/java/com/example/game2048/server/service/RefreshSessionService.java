package com.example.game2048.server.service;

import com.example.game2048.server.dto.response.AuthResponse;
import com.example.game2048.server.exception.InvalidRefreshTokenException;
import com.example.game2048.server.security.AccessTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefreshSessionService {
    private final JdbcTemplate jdbc;
    private final PlayerService players;
    private final AccessTokenService access;
    private final long ttl;
    private final SecureRandom random = new SecureRandom();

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
        var jwt = access.issue(playerId);
        String refresh = generate();
        Instant now = Instant.now();
        Instant expires = now.plusSeconds(ttl);
        jdbc.update("INSERT INTO refresh_sessions(id, player_id, token_hash, created_at, expires_at) VALUES (?, ?, ?, ?, ?)",
                UUID.randomUUID(), playerId, hash(refresh), sqlTime(now), sqlTime(expires));
        return new AuthResponse(jwt.accessToken(), "Bearer", jwt.expiresAt(), player, refresh, expires);
    }

    @Transactional
    public AuthResponse rotate(String token) {
        String oldHash = checkedHash(token);
        var rows = jdbc.query("SELECT id, player_id, expires_at FROM refresh_sessions WHERE token_hash = ? FOR UPDATE",
                (rs, n) -> new SessionRow(rs.getObject("id", UUID.class), rs.getObject("player_id", UUID.class),
                        rs.getObject("expires_at", OffsetDateTime.class).toInstant()), oldHash);
        if (rows.isEmpty()) throw new InvalidRefreshTokenException();
        var row = rows.getFirst();
        Instant now = Instant.now();
        if (!row.expiresAt().isAfter(now)) throw new InvalidRefreshTokenException();
        var player = players.getProfile(row.playerId());
        var jwt = access.issue(row.playerId());
        String next = generate();
        Instant expires = now.plusSeconds(ttl);
        jdbc.update("UPDATE refresh_sessions SET token_hash = ?, expires_at = ? WHERE id = ?",
                hash(next), sqlTime(expires), row.id());
        return new AuthResponse(jwt.accessToken(), "Bearer", jwt.expiresAt(), player, next, expires);
    }

    @Transactional
    public void revoke(String token) {
        jdbc.update("DELETE FROM refresh_sessions WHERE token_hash = ?", checkedHash(token));
    }

    private String generate() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String checkedHash(String token) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) throw new InvalidRefreshTokenException();
        return hash(token);
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA-256 unavailable", ex); }
    }

    private static OffsetDateTime sqlTime(Instant instant) { return instant.atOffset(ZoneOffset.UTC); }
    private record SessionRow(UUID id, UUID playerId, Instant expiresAt) {}
}
