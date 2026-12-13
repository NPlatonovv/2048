package com.example.game2048.server.service;

import com.example.game2048.server.security.InvalidGoogleTokenException;
import com.example.game2048.server.security.OpaqueToken;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class LoginChallengeService {
    private final JdbcTemplate jdbc;

    public LoginChallengeService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Challenge issue() {
        String nonce = OpaqueToken.generate();
        jdbc.update("INSERT INTO auth_login_challenges(nonce_hash, expires_at) VALUES (?, clock_timestamp() + INTERVAL '5 minutes')",
                OpaqueToken.hash(nonce));
        return new Challenge(nonce);
    }

    public void consume(String nonce) {
        if (!OpaqueToken.valid(nonce) || jdbc.update("""
                DELETE FROM auth_login_challenges WHERE nonce_hash = ? AND expires_at > clock_timestamp()
                """, OpaqueToken.hash(nonce)) != 1) {
            throw new InvalidGoogleTokenException();
        }
    }

    public record Challenge(String nonce) {
        @Override public String toString() { return "Challenge[nonce=REDACTED]"; }
    }
}
