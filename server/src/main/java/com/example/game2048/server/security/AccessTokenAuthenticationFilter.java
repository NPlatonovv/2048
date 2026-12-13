package com.example.game2048.server.security;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public final class AccessTokenAuthenticationFilter extends OncePerRequestFilter {
    private final AccessTokenService tokens;
    private final SecurityErrorHandler errors;

    public AccessTokenAuthenticationFilter(AccessTokenService tokens, SecurityErrorHandler errors) {
        this.tokens = tokens;
        this.errors = errors;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        List<String> headers = Collections.list(request.getHeaders(HttpHeaders.AUTHORIZATION));
        if (headers.isEmpty()) {
            chain.doFilter(request, response);
            return;
        }
        if (headers.size() != 1) {
            reject(request, response);
            return;
        }
        String header = headers.getFirst();
        if (!header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            reject(request, response);
            return;
        }
        String token = header.substring(7);
        if (token.length() > 4096 || !token.matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+")) {
            reject(request, response);
            return;
        }
        UUID playerId;
        try {
            playerId = tokens.verify(token);
        } catch (InvalidAccessTokenException ex) {
            reject(request, response);
            return;
        } catch (AccessTokenUnavailableException ex) {
            SecurityContextHolder.clearContext();
            errors.tokenUnavailable(request, response);
            return;
        }
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                playerId.toString(), null, List.of());
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        try {
            chain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void reject(HttpServletRequest request, HttpServletResponse response) throws IOException {
        SecurityContextHolder.clearContext();
        errors.commence(request, response, new BadCredentialsException("Invalid access token"));
    }
}
