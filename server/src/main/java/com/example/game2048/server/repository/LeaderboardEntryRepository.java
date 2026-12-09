package com.example.game2048.server.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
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

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            INSERT INTO leaderboard_entries (player_id, board_id, best_score, achieved_at)
            VALUES (:playerId, :boardId, :score, clock_timestamp())
            ON CONFLICT (player_id, board_id) DO UPDATE
            SET best_score = EXCLUDED.best_score,
                achieved_at = EXCLUDED.achieved_at
            WHERE leaderboard_entries.best_score < EXCLUDED.best_score
            """, nativeQuery = true)
    int recordBest(@Param("playerId") UUID playerId,
            @Param("boardId") String boardId, @Param("score") long score);

    @Query(value = """
            SELECT COUNT(*) + 1
            FROM leaderboard_entries candidate
            JOIN leaderboard_entries target ON target.board_id = candidate.board_id
            WHERE target.board_id = :boardId AND target.player_id = :playerId
              AND (candidate.best_score > target.best_score
                OR (candidate.best_score = target.best_score AND
                    (candidate.achieved_at, candidate.player_id) <
                    (target.achieved_at, target.player_id)))
            """, nativeQuery = true)
    long findPosition(@Param("boardId") String boardId, @Param("playerId") UUID playerId);
}
