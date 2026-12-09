package com.example.game2048.server.dto.response;

import java.time.Instant;
import java.util.UUID;

public record LeaderboardEntryResponse(

        long position,

        UUID playerId,

        String nickname,

        long bestScore,

        Instant achievedAt

) {
}