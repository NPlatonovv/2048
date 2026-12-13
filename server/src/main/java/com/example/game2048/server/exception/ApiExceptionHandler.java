package com.example.game2048.server.exception;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.example.game2048.server.security.InvalidGoogleTokenException;
import com.example.game2048.server.security.GoogleVerificationUnavailableException;
import com.example.game2048.server.security.AccessTokenUnavailableException;
import com.example.game2048.server.dto.response.ApiErrorResponse;
import com.example.game2048.server.dto.response.FieldErrorResponse;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ResponseEntity<Object> invalidRefreshToken(InvalidRefreshTokenException ex, WebRequest request) {
        return respond(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Invalid refresh token", request);
    }

    @ExceptionHandler(InvalidGoogleTokenException.class)
    public ResponseEntity<Object> invalidGoogleToken(InvalidGoogleTokenException ex, WebRequest request) {
        return respond(HttpStatus.UNAUTHORIZED, "INVALID_GOOGLE_TOKEN", "Invalid Google ID token", request);
    }

    @ExceptionHandler(GoogleVerificationUnavailableException.class)
    public ResponseEntity<Object> googleUnavailable(GoogleVerificationUnavailableException ex, WebRequest request) {
        return respond(HttpStatus.SERVICE_UNAVAILABLE, "GOOGLE_VERIFICATION_UNAVAILABLE", "Google verification unavailable", request);
    }

    @ExceptionHandler(AccessTokenUnavailableException.class)
    public ResponseEntity<Object> accessTokenUnavailable(AccessTokenUnavailableException ex, WebRequest request) {
        return respond(HttpStatus.SERVICE_UNAVAILABLE, "ACCESS_TOKEN_UNAVAILABLE", "Access token service unavailable", request);
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<Object> invalidRequest(InvalidRequestException ex, WebRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", ex.getMessage(), request);
    }

    @ExceptionHandler(BoardNotFoundException.class)
    public ResponseEntity<Object> boardNotFound(BoardNotFoundException ex, WebRequest request) {
        return respond(HttpStatus.NOT_FOUND, "BOARD_NOT_FOUND", "Board not found", request);
    }

    @ExceptionHandler(PlayerNotFoundException.class)
    public ResponseEntity<Object> playerNotFound(PlayerNotFoundException ex, WebRequest request) {
        return respond(HttpStatus.NOT_FOUND, "PLAYER_NOT_FOUND", "Player not found", request);
    }

    @ExceptionHandler(BoardAccessDeniedException.class)
    public ResponseEntity<Object> forbidden(BoardAccessDeniedException ex, WebRequest request) {
        return respond(HttpStatus.FORBIDDEN, "BOARD_ACCESS_DENIED", "Access to board denied", request);
    }

    @ExceptionHandler(BoardConflictException.class)
    public ResponseEntity<Object> conflict(BoardConflictException ex, WebRequest request) {
        return respond(HttpStatus.CONFLICT, "BOARD_CONFLICT", ex.getMessage(), request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        var errors = ex.getBindingResult().getAllErrors().stream()
                .map(error -> new FieldErrorResponse(
                        error instanceof org.springframework.validation.FieldError field
                                ? field.getField() : "request",
                        error.getDefaultMessage() == null ? "Invalid value" : error.getDefaultMessage()))
                .distinct()
                .sorted(Comparator.comparing(FieldErrorResponse::field)
                        .thenComparing(FieldErrorResponse::message))
                .toList();
        return response(status, "VALIDATION_FAILED", "Request validation failed", errors, headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (request instanceof ServletWebRequest servlet && servlet.getResponse() != null
                && servlet.getResponse().isCommitted()) {
            return null;
        }
        if (status.is5xxServerError()) {
            logger.error("Server failed to process API request", ex);
            return response(status, "INTERNAL_ERROR", "Internal server error", List.of(), headers, request);
        }
        String code;
        String message;
        if (ex instanceof HttpMessageNotReadableException) {
            code = "MALFORMED_JSON";
            message = "Request body is missing or invalid JSON";
        } else if (ex instanceof MissingServletRequestParameterException) {
            code = "MISSING_PARAMETER";
            message = "Required request parameter is missing";
        } else if (ex instanceof TypeMismatchException) {
            code = "INVALID_PARAMETER";
            message = "Invalid request parameter";
        } else {
            code = switch (status.value()) {
                case 400 -> "INVALID_REQUEST";
                case 401 -> "AUTHENTICATION_REQUIRED";
                case 403 -> "ACCESS_DENIED";
                case 404 -> "ENDPOINT_NOT_FOUND";
                case 405 -> "METHOD_NOT_ALLOWED";
                case 406 -> "NOT_ACCEPTABLE";
                case 409 -> "CONFLICT";
                case 413 -> "PAYLOAD_TOO_LARGE";
                case 415 -> "UNSUPPORTED_MEDIA_TYPE";
                default -> "HTTP_ERROR";
            };
            HttpStatus known = HttpStatus.resolve(status.value());
            message = status.value() == 401 ? "Authentication required"
                    : known == null ? "Request failed" : known.getReasonPhrase();
        }
        return response(status, code, message, List.of(), headers, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> unexpected(Exception ex, WebRequest request) {
        return handleExceptionInternal(ex, null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    private ResponseEntity<Object> respond(HttpStatusCode status, String code,
            String message, WebRequest request) {
        return response(status, code, message, List.of(), new HttpHeaders(), request);
    }

    private ResponseEntity<Object> response(HttpStatusCode status, String code, String message,
            List<FieldErrorResponse> fieldErrors, HttpHeaders originalHeaders, WebRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(originalHeaders);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.remove(HttpHeaders.CONTENT_LENGTH);
        headers.setCacheControl("no-store");
        if (status.value() == 401 && headers.getFirst(HttpHeaders.WWW_AUTHENTICATE) == null) {
            headers.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        }
        String path = request instanceof ServletWebRequest servlet
                ? servlet.getRequest().getRequestURI() : "";
        ApiErrorResponse error = new ApiErrorResponse(status.value(), code, message,
                path, Instant.now(), fieldErrors);
        return new ResponseEntity<>(error, headers, status);
    }
}
