package com.example.game2048.server.entity;

import java.time.Instant;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

@Entity
@Table(name = "leaderboard_entries")
public class LeaderboardEntry {

    @EmbeddedId
    private LeaderboardEntryId id;

    @MapsId("playerId")
    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "player_id",
            nullable = false
    )
    private Player player;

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

    @Column(
            name = "best_score",
            nullable = false
    )
    private long bestScore;

    @Column(
            name = "achieved_at",
            nullable = false
    )
    private Instant achievedAt;

    protected LeaderboardEntry() {
    }

    public LeaderboardEntry(
            Player player,
            Board board,
            long bestScore,
            Instant achievedAt
    ) {

        if (bestScore < 0L) {
            throw new IllegalArgumentException(
                    "Score cannot be negative"
            );
        }

        this.player =
                Objects.requireNonNull(player);

        this.board =
                Objects.requireNonNull(board);

        this.id = new LeaderboardEntryId(
                player.getId(),
                board.getId()
        );

        this.bestScore = bestScore;

        this.achievedAt =
                Objects.requireNonNull(achievedAt);
    }

    public LeaderboardEntryId getId() {
        return id;
    }

    public Player getPlayer() {
        return player;
    }

    public Board getBoard() {
        return board;
    }

    public long getBestScore() {
        return bestScore;
    }

    public Instant getAchievedAt() {
        return achievedAt;
    }
}