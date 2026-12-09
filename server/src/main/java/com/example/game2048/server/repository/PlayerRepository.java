package com.example.game2048.server.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.game2048.server.entity.Player;

public interface PlayerRepository
        extends JpaRepository<Player, UUID> {

    Optional<Player> findByGoogleSubject(
            String googleSubject
    );

    boolean existsByGoogleSubject(
            String googleSubject
    );
}