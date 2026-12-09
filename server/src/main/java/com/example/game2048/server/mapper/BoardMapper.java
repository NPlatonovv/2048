package com.example.game2048.server.mapper;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.example.game2048.server.dto.response.BoardDetailsResponse;
import com.example.game2048.server.dto.response.BoardSummaryResponse;
import com.example.game2048.server.dto.response.CellResponse;
import com.example.game2048.server.entity.Board;
import com.example.game2048.server.entity.BoardCell;
import com.example.game2048.server.entity.Player;

@Component
public class BoardMapper {

    public BoardSummaryResponse toSummary(
            Board board,
            List<BoardCell> cells
    ) {

        List<CellResponse> mappedCells =
                mapCells(board, cells);

        return new BoardSummaryResponse(
                board.getId(),
                board.getName(),
                board.getGridType(),
                board.getBoardType(),
                board.getStatus(),
                getOwnerId(board),
                getOwnerNickname(board),
                mappedCells.size(),
                mappedCells
        );
    }

    public BoardDetailsResponse toDetails(
            Board board,
            List<BoardCell> cells
    ) {

        List<CellResponse> mappedCells =
                mapCells(board, cells);

        return new BoardDetailsResponse(
                board.getId(),
                board.getName(),
                board.getGridType(),
                board.getBoardType(),
                board.getStatus(),
                getOwnerId(board),
                getOwnerNickname(board),
                mappedCells.size(),
                mappedCells,
                board.getCreatedAt(),
                board.getUpdatedAt()
        );
    }

    private List<CellResponse> mapCells(
            Board board,
            List<BoardCell> cells
    ) {

        return cells.stream()
                .map(cell -> {

                    if (!board.getId().equals(
                            cell.getId().getBoardId()
                    )) {
                        throw new IllegalArgumentException(
                                "Cell belongs to another board"
                        );
                    }

                    return new CellResponse(
                            cell.getX(),
                            cell.getY()
                    );
                })
                .sorted(
                        Comparator
                                .comparingInt(CellResponse::x)
                                .thenComparingInt(CellResponse::y)
                )
                .toList();
    }

    private UUID getOwnerId(Board board) {

        Player owner = board.getOwner();

        return owner == null
                ? null
                : owner.getId();
    }

    private String getOwnerNickname(Board board) {

        Player owner = board.getOwner();

        return owner == null
                ? null
                : owner.getNickname();
    }
}