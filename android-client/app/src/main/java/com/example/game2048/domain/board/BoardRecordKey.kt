package com.example.game2048.domain.board

import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import java.util.Collections

data class BoardRecordKey(
    val boardId: String,
    val gridType: GridType,
    val cells: Set<CellPosition>
) {
    companion object {

        fun from(board: PlayableBoard): BoardRecordKey {
            return BoardRecordKey(
                boardId = board.id,
                gridType = board.gridType,
                cells = Collections.unmodifiableSet(
                    HashSet(board.definition.cells)
                )
            )
        }
    }
}