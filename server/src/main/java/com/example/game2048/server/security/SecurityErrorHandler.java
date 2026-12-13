package com.example.game2048.server.security;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.example.game2048.server.dto.response.ApiErrorResponse;
import tools.jackson.databind.ObjectMapper;

@Component
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {
    private final ObjectMapper mapper;

    public SecurityErrorHandler(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        write(request, response, 401, "AUTHENTICATION_REQUIRED", "Authentication required");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException exception) throws IOException {
        write(request, response, 403, "ACCESS_DENIED", "Forbidden");
    }

    public void tokenUnavailable(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        write(request, response, 503, "ACCESS_TOKEN_UNAVAILABLE", "Access token service unavailable");
    }

    public void rateLimited(HttpServletRequest request, HttpServletResponse response, long retryAfter)
            throws IOException {
        response.setHeader("Retry-After", Long.toString(retryAfter));
        write(request, response, 429, "RATE_LIMITED", "Too many requests. Try again later");
    }

    public void payloadTooLarge(HttpServletRequest request, HttpServletResponse response) throws IOException {
        write(request, response, 413, "PAYLOAD_TOO_LARGE", "Request body too large");
    }

    private void write(HttpServletRequest request, HttpServletResponse response,
            int status, String code, String message) throws IOException {
        if (response.isCommitted()) return;
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        mapper.writeValue(response.getOutputStream(), new ApiErrorResponse(status,
                code, message, request.getRequestURI(), Instant.now(), List.of()));
    }
}
