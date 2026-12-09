package com.example.game2048.server.repository;

import java.util.List;
import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.game2048.server.entity.BoardCell;
import com.example.game2048.server.entity.BoardCellId;

public interface BoardCellRepository
        extends JpaRepository<BoardCell, BoardCellId> {

    List<BoardCell> findAllById_BoardIdOrderById_XAscId_YAsc(
            String boardId
    );

    long countById_BoardId(
            String boardId
    );
    List<BoardCell> findAllById_BoardIdIn(Collection<String> boardIds);
}
