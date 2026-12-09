package com.example.game2048.server.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.game2048.server.entity.Board;
import com.example.game2048.server.entity.BoardStatus;
import com.example.game2048.server.entity.BoardType;

public interface BoardRepository
        extends JpaRepository<Board, String> {

    List<Board> findAllByBoardTypeOrderByIdAsc(
            BoardType boardType
    );

    List<Board> findAllByOwner_IdOrderByCreatedAtDescIdAsc(
            UUID ownerId
    );

    Page<Board> findAllByBoardTypeAndStatusOrderByCreatedAtDescIdAsc(
            BoardType boardType,
            BoardStatus status,
            Pageable pageable
    );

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
}