package com.example.game2048.server.dto.response;

import java.time.Instant;
import java.util.UUID;

public record PlayerResponse(

        UUID id,

        String nickname,

        Instant createdAt

) {
}