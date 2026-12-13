package com.example.game2048.server.security;

public final class InvalidGoogleTokenException extends RuntimeException {
    public InvalidGoogleTokenException() {
        super("Invalid Google ID token");
    }
}
