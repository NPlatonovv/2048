package com.example.game2048.server.service;

import com.example.game2048.server.dto.request.GoogleLoginRequest;
import com.example.game2048.server.dto.response.AuthResponse;
import com.example.game2048.server.exception.InvalidRequestException;
import com.example.game2048.server.security.GoogleTokenVerifier;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import com.example.game2048.server.security.InvalidGoogleTokenException;
import com.example.game2048.server.security.OpaqueToken;

@Service
public class AuthService {
    private final GoogleTokenVerifier google;
    private final PlayerService players;
    private final RefreshSessionService sessions;
    private final LoginChallengeService challenges;
    private final boolean nonceRequired;

    public AuthService(GoogleTokenVerifier google, PlayerService players, RefreshSessionService sessions,
            LoginChallengeService challenges, @Value("${app.auth.google.nonce-required:true}") boolean nonceRequired) {
        this.google = google;
        this.players = players;
        this.sessions = sessions;
        this.challenges = challenges;
        this.nonceRequired = nonceRequired;
    }

    public AuthResponse login(GoogleLoginRequest request) {
        if (request == null || request.idToken() == null || request.idToken().isBlank()
                || request.idToken().length() > 16384) {
            throw new InvalidRequestException("Invalid Google login request");
        }
        String subject;
        if (request.nonce() == null && !nonceRequired) {
            subject = google.verify(request.idToken());
        } else {
            if (!OpaqueToken.valid(request.nonce())) throw new InvalidGoogleTokenException();
            subject = google.verify(request.idToken(), request.nonce());
            challenges.consume(request.nonce());
        }
        var player = players.getOrCreatePlayer(subject);
        return sessions.create(player.id());
    }
}
