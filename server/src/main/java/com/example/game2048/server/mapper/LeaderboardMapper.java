package com.example.game2048.server.mapper;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.example.game2048.server.dto.response.LeaderboardEntryResponse;
import com.example.game2048.server.dto.response.LeaderboardResponse;
import com.example.game2048.server.entity.LeaderboardEntry;

@Component
public class LeaderboardMapper {

    public LeaderboardEntryResponse toEntryResponse(
            LeaderboardEntry entry,
            long position
    ) {

        if (position < 1L) {
            throw new IllegalArgumentException(
                    "Position must be positive"
            );
        }

        return new LeaderboardEntryResponse(
                position,
                entry.getId().getPlayerId(),
                entry.getPlayer().getNickname(),
                entry.getBestScore(),
                entry.getAchievedAt()
        );
    }

    public LeaderboardResponse toResponse(
            String boardId,
            List<LeaderboardEntry> topEntries,
            LeaderboardEntryResponse currentPlayerEntry,
            long totalPlayers
    ) {

        List<LeaderboardEntryResponse> mappedEntries =
                new ArrayList<>(topEntries.size());

        long position = 1L;

        for (LeaderboardEntry entry : topEntries) {

            if (!boardId.equals(
                    entry.getId().getBoardId()
            )) {
                throw new IllegalArgumentException(
                        "Entry belongs to another board"
                );
            }

            mappedEntries.add(
                    toEntryResponse(
                            entry,
                            position++
                    )
            );
        }

        return new LeaderboardResponse(
                boardId,
                mappedEntries,
                currentPlayerEntry,
                totalPlayers
        );
    }
}