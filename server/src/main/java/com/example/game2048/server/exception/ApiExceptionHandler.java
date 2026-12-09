package com.example.game2048.server.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<Void> invalidRequest(InvalidRequestException ex) {
        return ResponseEntity.badRequest().build();
    }

    @ExceptionHandler({BoardNotFoundException.class, PlayerNotFoundException.class})
    public ResponseEntity<Void> notFound(RuntimeException ex) {
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(BoardAccessDeniedException.class)
    public ResponseEntity<Void> forbidden(BoardAccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    @ExceptionHandler(BoardConflictException.class)
    public ResponseEntity<Void> conflict(BoardConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
}
