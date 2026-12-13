package com.example.game2048.server.security;

public final class GoogleVerificationUnavailableException extends RuntimeException {
    public GoogleVerificationUnavailableException() {
        super("Google token verification unavailable");
    }
}
