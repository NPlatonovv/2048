package com.example.game2048.server.dto.response;

import java.util.List;

public record BoardPageResponse(List<BoardSummaryResponse> items,
        int page, int size, long totalElements, int totalPages) {
    public BoardPageResponse {
        items = List.copyOf(items);
    }
}
