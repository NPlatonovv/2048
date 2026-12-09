package com.example.game2048.server.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.example.game2048.server.entity.BoardStatus;
import com.example.game2048.server.entity.BoardType;
import com.example.game2048.server.entity.GridType;

public record BoardDetailsResponse(

        String id,

        String name,

        GridType gridType,

        BoardType boardType,

        BoardStatus status,

        UUID ownerId,

        String ownerNickname,

        int cellCount,

        List<CellResponse> cells,

        Instant createdAt,

        Instant updatedAt

) {

    public BoardDetailsResponse {
        cells = List.copyOf(cells);
    }
}