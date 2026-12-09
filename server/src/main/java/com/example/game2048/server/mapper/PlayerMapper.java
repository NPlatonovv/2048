package com.example.game2048.server.mapper;

import org.springframework.stereotype.Component;

import com.example.game2048.server.dto.response.PlayerResponse;
import com.example.game2048.server.entity.Player;

@Component
public class PlayerMapper {

    public PlayerResponse toResponse(Player player) {

        return new PlayerResponse(
                player.getId(),
                player.getNickname(),
                player.getCreatedAt()
        );
    }
}