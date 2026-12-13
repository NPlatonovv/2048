package com.example.game2048.server.security;

public final class AccessTokenUnavailableException extends RuntimeException {
    public AccessTokenUnavailableException() {
        super("Access token service unavailable");
    }
}
