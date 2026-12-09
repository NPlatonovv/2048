package com.example.game2048.server.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.game2048.server.entity.LeaderboardEntry;
import com.example.game2048.server.entity.LeaderboardEntryId;

public interface LeaderboardEntryRepository
        extends JpaRepository<
                LeaderboardEntry,
                LeaderboardEntryId
        > {

    @EntityGraph(attributePaths = "player")
    @Query("""
            SELECT entry
            FROM LeaderboardEntry entry
            WHERE entry.id.boardId = :boardId
            ORDER BY
                entry.bestScore DESC,
                entry.achievedAt ASC,
                entry.id.playerId ASC
            """)
    List<LeaderboardEntry> findRanking(
            @Param("boardId") String boardId,
            Pageable pageable
    );

    long countById_BoardId(
            String boardId
    );
}