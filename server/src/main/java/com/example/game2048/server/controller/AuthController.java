package com.example.game2048.server.controller;

import com.example.game2048.server.dto.request.GoogleLoginRequest;
import com.example.game2048.server.dto.request.RefreshTokenRequest;
import com.example.game2048.server.service.RefreshSessionService;
import com.example.game2048.server.service.LoginChallengeService;
import com.example.game2048.server.dto.response.AuthResponse;
import com.example.game2048.server.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService service;

    private final RefreshSessionService sessions;
    private final LoginChallengeService challenges;

    public AuthController(AuthService service, RefreshSessionService sessions, LoginChallengeService challenges) {
        this.service = service;
        this.sessions = sessions;
        this.challenges = challenges;
    }

    @PostMapping("/challenge")
    public ResponseEntity<LoginChallengeService.Challenge> challenge() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(challenges.issue());
    }

    @PostMapping("/google")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody GoogleLoginRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.login(request));
    }
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(sessions.rotate(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        sessions.revoke(request.refreshToken());
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
