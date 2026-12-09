package com.example.game2048.server.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

import com.example.game2048.server.entity.Board;
import com.example.game2048.server.entity.BoardStatus;
import com.example.game2048.server.entity.BoardType;

public interface BoardRepository
        extends JpaRepository<Board, String> {

    @EntityGraph(attributePaths = "owner")
    List<Board> findAllByBoardTypeOrderByIdAsc(
            BoardType boardType
    );

    @EntityGraph(attributePaths = "owner")
    List<Board> findAllByOwner_IdOrderByCreatedAtDescIdAsc(
            UUID ownerId
    );

    @EntityGraph(attributePaths = "owner")
    Page<Board> findAllByBoardTypeAndStatusOrderByCreatedAtDescIdAsc(
            BoardType boardType,
            BoardStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "owner")
    Page<Board> findAllByBoardTypeAndStatusAndNameContainingIgnoreCaseOrderByCreatedAtDescIdAsc(
            BoardType boardType,
            BoardStatus status,
            String name,
            Pageable pageable
    );

    boolean existsByIdAndOwner_Id(
            String boardId,
            UUID ownerId
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Board b where b.id = :id")
    Optional<Board> findByIdForUpdate(@Param("id") String id);
    @Modifying
    @Query(value = """
            INSERT INTO boards (id, owner_id, name, grid_type, board_type, status)
            VALUES (:id, :owner, :name, :gridType, 'CUSTOM', 'PUBLISHED')
            ON CONFLICT (id) DO NOTHING
            """, nativeQuery = true)
    int insertCustomIfAbsent(@Param("id") String id, @Param("owner") UUID owner,
            @Param("name") String name, @Param("gridType") String gridType);
}
