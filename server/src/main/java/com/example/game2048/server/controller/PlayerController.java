package com.example.game2048.server.controller;

import java.security.Principal;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import com.example.game2048.server.dto.request.UpdateNicknameRequest;
import com.example.game2048.server.dto.response.PlayerResponse;
import com.example.game2048.server.security.CurrentPlayer;
import com.example.game2048.server.security.RequiresPlayer;
import com.example.game2048.server.service.PlayerService;

@RestController
@RequestMapping("/api/v1/players/me")
public class PlayerController {
    private final PlayerService service;

    public PlayerController(PlayerService service) {
        this.service = service;
    }

    @RequiresPlayer
    @GetMapping
    public PlayerResponse getProfile(Principal principal) {
        return service.getProfile(CurrentPlayer.require(principal));
    }

    @RequiresPlayer
    @PatchMapping("/nickname")
    public PlayerResponse updateNickname(Principal principal,
            @Valid @RequestBody UpdateNicknameRequest request) {
        return service.updateNickname(CurrentPlayer.require(principal), request);
    }
}
