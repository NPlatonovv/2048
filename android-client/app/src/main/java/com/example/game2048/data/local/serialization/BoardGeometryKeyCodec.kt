package com.example.game2048.data.local.serialization

import com.example.game2048.core.CellPosition
import com.example.game2048.domain.board.BoardRecordKey

object BoardGeometryKeyCodec {

    fun encode(key: BoardRecordKey): String {

        val sortedCells = key.cells.sortedWith(
            compareBy<CellPosition> {
                it.x()
            }.thenBy {
                it.y()
            }
        )

        return buildString {

            append("v1|")
            append(key.gridType.name)
            append("|")

            sortedCells.forEachIndexed { index, position ->

                if (index > 0) {
                    append(";")
                }

                append(position.x())
                append(",")
                append(position.y())
            }
        }
    }
}