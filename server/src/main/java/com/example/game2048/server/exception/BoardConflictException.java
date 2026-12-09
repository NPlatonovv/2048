package com.example.game2048.server.exception;

public class BoardConflictException extends RuntimeException {
    public BoardConflictException(String message) {
        super(message);
    }
}
