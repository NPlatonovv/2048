package com.example.game2048.server.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.game2048.server.entity.Player;

public interface PlayerRepository extends JpaRepository<Player, UUID> {

    Optional<Player> findByGoogleSubject(String googleSubject);

    boolean existsByGoogleSubject(String googleSubject);

    @Modifying
    @Query(value = """
            INSERT INTO players (google_subject, nickname)
            VALUES (:subject, :nickname)
            ON CONFLICT (google_subject) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("subject") String subject,
            @Param("nickname") String nickname
    );
}
