package com.example.game2048.server.exception;

import java.util.UUID;

public class PlayerNotFoundException extends RuntimeException {

    public PlayerNotFoundException(UUID playerId) {
        super("Player not found: " + playerId);
    }
}
