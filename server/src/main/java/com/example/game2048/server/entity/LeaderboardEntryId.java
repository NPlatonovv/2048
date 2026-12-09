package com.example.game2048.server.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class LeaderboardEntryId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(
            name = "player_id",
            nullable = false
    )
    private UUID playerId;

    @Column(
            name = "board_id",
            nullable = false,
            length = 64
    )
    private String boardId;

    protected LeaderboardEntryId() {
    }

    public LeaderboardEntryId(
            UUID playerId,
            String boardId
    ) {
        this.playerId =
                Objects.requireNonNull(playerId);

        this.boardId =
                Objects.requireNonNull(boardId);
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getBoardId() {
        return boardId;
    }

    @Override
    public boolean equals(Object object) {

        if (this == object) {
            return true;
        }

        if (!(object instanceof LeaderboardEntryId other)) {
            return false;
        }

        return Objects.equals(playerId, other.playerId)
                && Objects.equals(boardId, other.boardId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(playerId, boardId);
    }
}