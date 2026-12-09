package com.example.game2048.server.entity;

import java.time.Instant;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "boards")
public class Board {

    @Id
    @Column(
            name = "id",
            nullable = false,
            length = 64,
            updatable = false
    )
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "owner_id",
            updatable = false
    )
    private Player owner;

    @Column(
            name = "name",
            nullable = false,
            length = 50,
            updatable = false
    )
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "grid_type",
            nullable = false,
            length = 16,
            updatable = false
    )
    private GridType gridType;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "board_type",
            nullable = false,
            length = 16,
            updatable = false
    )
    private BoardType boardType;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 16
    )
    private BoardStatus status;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private Instant updatedAt;

    protected Board() {
    }

    public Board(
            String id,
            Player owner,
            String name,
            GridType gridType
    ) {
        this.id = Objects.requireNonNull(id);

        this.owner = Objects.requireNonNull(owner);

        this.name = Objects.requireNonNull(name);

        this.gridType =
                Objects.requireNonNull(gridType);

        this.boardType = BoardType.CUSTOM;
        this.status = BoardStatus.PUBLISHED;

        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;
    }

    public void hide() {

        ensureCustomBoard();

        if (status == BoardStatus.HIDDEN) {
            return;
        }

        status = BoardStatus.HIDDEN;
        updatedAt = Instant.now();
    }

    public void publish() {

        ensureCustomBoard();

        if (status == BoardStatus.PUBLISHED) {
            return;
        }

        status = BoardStatus.PUBLISHED;
        updatedAt = Instant.now();
    }

    private void ensureCustomBoard() {

        if (boardType != BoardType.CUSTOM) {

            throw new IllegalStateException(
                    "Standard board status cannot be changed"
            );
        }
    }

    public boolean isPublished() {
        return status == BoardStatus.PUBLISHED;
    }

    public boolean isCustom() {
        return boardType == BoardType.CUSTOM;
    }

    public String getId() {
        return id;
    }

    public Player getOwner() {
        return owner;
    }

    public String getName() {
        return name;
    }

    public GridType getGridType() {
        return gridType;
    }

    public BoardType getBoardType() {
        return boardType;
    }

    public BoardStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}