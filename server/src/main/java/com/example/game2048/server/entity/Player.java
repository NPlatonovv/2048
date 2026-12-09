package com.example.game2048.server.entity;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "players")
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(
            name = "id",
            nullable = false,
            updatable = false
    )
    private UUID id;

    @Column(
            name = "google_subject",
            nullable = false,
            unique = true,
            length = 255,
            updatable = false
    )
    private String googleSubject;

    @Column(
            name = "nickname",
            nullable = false,
            length = 50
    )
    private String nickname;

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

    protected Player() {
    }

    public Player(
            String googleSubject,
            String nickname
    ) {
        this.googleSubject =
                Objects.requireNonNull(googleSubject);

        this.nickname =
                Objects.requireNonNull(nickname);

        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;
    }

    public void changeNickname(String nickname) {

        String newNickname =
                Objects.requireNonNull(nickname);

        if (Objects.equals(this.nickname, newNickname)) {
            return;
        }

        this.nickname = newNickname;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getGoogleSubject() {
        return googleSubject;
    }

    public String getNickname() {
        return nickname;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}