package com.example.game2048.ui.boardeditor

import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType

object EditorGrid {

    const val SQUARE_SIZE = 9

    fun availableCells(
        gridType: GridType
    ): Set<CellPosition> {
        return when (gridType) {
            GridType.SQUARE -> buildSet {
                for (y in 0 until SQUARE_SIZE) {
                    for (x in 0 until SQUARE_SIZE) {
                        add(CellPosition(x, y))
                    }
                }
            }

            GridType.HEXAGONAL -> emptySet()
        }
    }

    fun initialCells(
        gridType: GridType
    ): Set<CellPosition> {
        return when (gridType) {
            GridType.SQUARE -> buildSet {
                val start = (SQUARE_SIZE - 4) / 2

                for (y in start until start + 4) {
                    for (x in start until start + 4) {
                        add(CellPosition(x, y))
                    }
                }
            }

            GridType.HEXAGONAL -> emptySet()
        }
    }
}