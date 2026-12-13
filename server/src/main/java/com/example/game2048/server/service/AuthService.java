package com.example.game2048.server.service;

import com.example.game2048.server.dto.request.GoogleLoginRequest;
import com.example.game2048.server.dto.response.AuthResponse;
import com.example.game2048.server.exception.InvalidRequestException;
import com.example.game2048.server.security.AccessTokenService;
import com.example.game2048.server.security.GoogleTokenVerifier;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final GoogleTokenVerifier google;
    private final PlayerService players;
    private final AccessTokenService tokens;

    public AuthService(GoogleTokenVerifier google, PlayerService players, AccessTokenService tokens) {
        this.google = google;
        this.players = players;
        this.tokens = tokens;
    }

    public AuthResponse login(GoogleLoginRequest request) {
        if (request == null || request.idToken() == null || request.idToken().isBlank()
                || request.idToken().length() > 16384) {
            throw new InvalidRequestException("Invalid Google login request");
        }
        String subject = google.verify(request.idToken());
        var player = players.getOrCreatePlayer(subject);
        var token = tokens.issue(player.id());
        return new AuthResponse(token.accessToken(), "Bearer", token.expiresAt(), player);
    }
}
