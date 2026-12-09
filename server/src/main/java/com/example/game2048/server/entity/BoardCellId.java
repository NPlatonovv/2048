package com.example.game2048.server.entity;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class BoardCellId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(
            name = "board_id",
            nullable = false,
            length = 64
    )
    private String boardId;

    @Column(name = "x", nullable = false)
    private int x;

    @Column(name = "y", nullable = false)
    private int y;

    protected BoardCellId() {
    }

    public BoardCellId(
            String boardId,
            int x,
            int y
    ) {
        this.boardId =
                Objects.requireNonNull(boardId);

        this.x = x;
        this.y = y;
    }

    public String getBoardId() {
        return boardId;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    @Override
    public boolean equals(Object object) {

        if (this == object) {
            return true;
        }

        if (!(object instanceof BoardCellId other)) {
            return false;
        }

        return x == other.x
                && y == other.y
                && Objects.equals(
                        boardId,
                        other.boardId
                );
    }

    @Override
    public int hashCode() {
        return Objects.hash(boardId, x, y);
    }
}