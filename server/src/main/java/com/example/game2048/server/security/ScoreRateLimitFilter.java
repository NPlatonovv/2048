package com.example.game2048.server.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

public final class ScoreRateLimitFilter extends OncePerRequestFilter {
    private final AuthRateLimiter limiter;
    private final SecurityErrorHandler errors;

    public ScoreRateLimitFilter(AuthRateLimiter limiter, SecurityErrorHandler errors) {
        this.limiter = limiter;
        this.errors = errors;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        if (request.getPathInfo() != null) path += request.getPathInfo();
        if (path.isEmpty()) path = request.getRequestURI().substring(request.getContextPath().length());
        return !"POST".equals(request.getMethod()) || !path.matches("/api/v1/boards/[^/]+/leaderboard");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        long retry = limiter.retryAfterSeconds(request.getRemoteAddr());
        if (retry > 0) {
            errors.rateLimited(request, response, retry);
            return;
        }
        if (request.getContentLengthLong() > 32768) {
            errors.payloadTooLarge(request, response);
            return;
        }
        chain.doFilter(request, response);
    }
}
