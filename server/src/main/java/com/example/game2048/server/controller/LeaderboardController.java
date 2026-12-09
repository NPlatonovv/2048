package com.example.game2048.server.controller;

import java.security.Principal;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import com.example.game2048.server.dto.request.SubmitScoreRequest;
import com.example.game2048.server.dto.response.LeaderboardResponse;
import com.example.game2048.server.security.CurrentPlayer;
import com.example.game2048.server.security.RequiresPlayer;
import com.example.game2048.server.service.LeaderboardService;

@RestController
@RequestMapping("/api/v1/boards/{id}/leaderboard")
public class LeaderboardController {
    private final LeaderboardService service;

    public LeaderboardController(LeaderboardService service) {
        this.service = service;
    }

    @GetMapping
    public LeaderboardResponse getLeaderboard(@PathVariable("id") String id,
            Principal principal) {
        return service.getLeaderboard(id, CurrentPlayer.optional(principal));
    }

    @RequiresPlayer
    @PostMapping
    public LeaderboardResponse submitScore(@PathVariable("id") String id,
            Principal principal, @Valid @RequestBody SubmitScoreRequest request) {
        return service.submitScore(CurrentPlayer.require(principal), id, request);
    }
}
