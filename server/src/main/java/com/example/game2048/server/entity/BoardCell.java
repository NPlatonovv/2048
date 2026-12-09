package com.example.game2048.server.entity;

import java.util.Objects;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

@Entity
@Table(name = "board_cells")
public class BoardCell {

    @EmbeddedId
    private BoardCellId id;

    @MapsId("boardId")
    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "board_id",
            nullable = false
    )
    private Board board;

    protected BoardCell() {
    }

    public BoardCell(
            Board board,
            int x,
            int y
    ) {
        this.board = Objects.requireNonNull(board);

        this.id = new BoardCellId(
                board.getId(),
                x,
                y
        );
    }

    public BoardCellId getId() {
        return id;
    }

    public Board getBoard() {
        return board;
    }

    public int getX() {
        return id.getX();
    }

    public int getY() {
        return id.getY();
    }
}