package com.example.game2048.server.dto.response;

import java.time.Instant;

public record AuthResponse(String accessToken, String tokenType, Instant expiresAt, PlayerResponse player, String refreshToken, Instant refreshExpiresAt) {
    @Override
    public String toString() {
        return "AuthResponse[accessToken=REDACTED, tokenType=" + tokenType + ", expiresAt=" + expiresAt + "]";
    }
}
