package com.example.game2048.data.local.mapper

import com.example.game2048.core.GridType
import com.example.game2048.data.local.entity.CustomBoardEntity
import com.example.game2048.data.local.serialization.CellPositionJsonCodec
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.domain.board.CustomBoard

object CustomBoardMapper {

    fun toEntity(
        board: CustomBoard,
        createdAt: Long,
        updatedAt: Long
    ): CustomBoardEntity {

        return CustomBoardEntity(
            id = board.id,
            title = board.title,
            gridType = board.gridType.name,
            status = board.status.name,
            cellsJson = CellPositionJsonCodec.encode(
                board.definition.cells
            ),
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    fun toDomain(
        entity: CustomBoardEntity
    ): CustomBoard {

        return CustomBoard.restore(
            id = entity.id,
            name = entity.title,
            gridType = GridType.valueOf(
                entity.gridType
            ),
            cells = CellPositionJsonCodec.decode(
                entity.cellsJson
            ),
            status = BoardStatus.valueOf(
                entity.status
            )
        )
    }
}