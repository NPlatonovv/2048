package com.example.game2048.server.mapper;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.example.game2048.server.dto.response.PlayerResponse;
import com.example.game2048.server.entity.Player;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlayerMapperTest {

    private final PlayerMapper mapper =
            new PlayerMapper();

    @Test
    void shouldMapPlayerToResponse() {

        UUID id = UUID.randomUUID();

        Instant createdAt = Instant.parse(
                "2026-01-01T12:00:00Z"
        );

        Player player = mock(Player.class);

        when(player.getId())
                .thenReturn(id);

        when(player.getNickname())
                .thenReturn("HexMaster");

        when(player.getCreatedAt())
                .thenReturn(createdAt);

        PlayerResponse response =
                mapper.toResponse(player);

        assertEquals(id, response.id());

        assertEquals(
                "HexMaster",
                response.nickname()
        );

        assertEquals(
                createdAt,
                response.createdAt()
        );
    }

    @Test
    void shouldNotAccessGoogleSubject() {

        Player player = mock(Player.class);

        mapper.toResponse(player);

        verify(player, never())
                .getGoogleSubject();
    }
}