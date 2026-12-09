package com.example.game2048.ui.boardeditor

import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.CustomBoardValidator
import kotlin.math.abs

object EditorGrid {

    const val SQUARE_SIZE = CustomBoardValidator.SQUARE_SIZE

    const val HEXAGONAL_RADIUS = CustomBoardValidator.HEXAGONAL_RADIUS

    const val INITIAL_HEXAGONAL_RADIUS = 2

    private val squareWorkspace = buildSet {
        for (y in 0 until SQUARE_SIZE) {
            for (x in 0 until SQUARE_SIZE) {
                add(CellPosition(x, y))
            }
        }
    }

    private val initialSquare = buildSet {
        val start = (SQUARE_SIZE - 4) / 2

        for (y in start until start + 4) {
            for (x in start until start + 4) {
                add(CellPosition(x, y))
            }
        }
    }

    private val hexagonalWorkspace =
        createHexagonalCells(HEXAGONAL_RADIUS)

    private val initialHexagonal =
        createHexagonalCells(INITIAL_HEXAGONAL_RADIUS)

    fun availableCells(
        gridType: GridType
    ): Set<CellPosition> {
        return when (gridType) {
            GridType.SQUARE -> squareWorkspace
            GridType.HEXAGONAL -> hexagonalWorkspace
        }
    }

    fun initialCells(
        gridType: GridType
    ): Set<CellPosition> {
        return when (gridType) {
            GridType.SQUARE -> initialSquare
            GridType.HEXAGONAL -> initialHexagonal
        }
    }

    fun otherGridType(
        gridType: GridType
    ): GridType {
        return when (gridType) {
            GridType.SQUARE -> GridType.HEXAGONAL
            GridType.HEXAGONAL -> GridType.SQUARE
        }
    }

    private fun createHexagonalCells(
        radius: Int
    ): Set<CellPosition> = buildSet {

        for (r in -radius..radius) {
            for (q in -radius..radius) {

                if (abs(q + r) <= radius) {
                    add(CellPosition(q, r))
                }
            }
        }
    }
}