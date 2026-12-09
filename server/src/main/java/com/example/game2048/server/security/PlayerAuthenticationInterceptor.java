package com.example.game2048.server.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

public class PlayerAuthenticationInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
            Object handler) {
        if (handler instanceof HandlerMethod method
                && method.hasMethodAnnotation(RequiresPlayer.class)) {
            CurrentPlayer.require(request.getUserPrincipal());
        }
        return true;
    }
}
