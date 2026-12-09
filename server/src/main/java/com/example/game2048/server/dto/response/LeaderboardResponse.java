package com.example.game2048.server.dto.response;

import java.util.List;

public record LeaderboardResponse(

        String boardId,

        List<LeaderboardEntryResponse> topEntries,

        LeaderboardEntryResponse currentPlayerEntry,

        long totalPlayers

) {

    public LeaderboardResponse {
        topEntries = List.copyOf(topEntries);
    }
}