package com.example.game2048.domain.board

import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType

object CustomBoardValidator {

    const val MIN_CELLS = 7
    const val SQUARE_SIZE = 9
    const val HEXAGONAL_RADIUS = 4
    const val MAX_SQUARE_CELLS = SQUARE_SIZE * SQUARE_SIZE
    const val MAX_HEXAGONAL_CELLS =
        1 + 3 * HEXAGONAL_RADIUS * (HEXAGONAL_RADIUS + 1)
    const val MAX_CELLS = MAX_SQUARE_CELLS
    const val MAX_NAME_LENGTH = 50

    fun maxCells(gridType: GridType): Int = when (gridType) {
        GridType.SQUARE -> MAX_SQUARE_CELLS
        GridType.HEXAGONAL -> MAX_HEXAGONAL_CELLS
    }

    fun isValidCellCount(gridType: GridType, count: Int): Boolean =
        count in MIN_CELLS..maxCells(gridType)

    fun isValidCellPosition(gridType: GridType, position: CellPosition): Boolean {
        val x = position.x()
        val y = position.y()
        return when (gridType) {
            GridType.SQUARE -> x in 0 until SQUARE_SIZE && y in 0 until SQUARE_SIZE
            GridType.HEXAGONAL ->
                x in -HEXAGONAL_RADIUS..HEXAGONAL_RADIUS &&
                    y in -HEXAGONAL_RADIUS..HEXAGONAL_RADIUS &&
                    kotlin.math.abs(x + y) <= HEXAGONAL_RADIUS
        }
    }

    fun hasValidCellPositions(gridType: GridType, cells: Set<CellPosition>): Boolean =
        cells.all { isValidCellPosition(gridType, it) }

    fun validate(
        name: String,
        gridType: GridType,
        cells: Set<CellPosition>
    ): BoardValidationResult {

        val errors = mutableSetOf<BoardValidationError>()

        val normalizedName = name.trim()

        if (normalizedName.isEmpty()) {
            errors.add(
                BoardValidationError.EMPTY_NAME
            )
        }

        if (normalizedName.length > MAX_NAME_LENGTH) {
            errors.add(
                BoardValidationError.NAME_TOO_LONG
            )
        }

        if (cells.size < MIN_CELLS) {
            errors.add(
                BoardValidationError.TOO_FEW_CELLS
            )
        }

        if (cells.size > maxCells(gridType)) {
            errors.add(
                BoardValidationError.TOO_MANY_CELLS
            )
        }

        val validPositions = hasValidCellPositions(gridType, cells)
        if (!validPositions) {
            errors.add(BoardValidationError.INVALID_CELL_POSITION)
        }

        if (isValidCellCount(gridType, cells.size) && validPositions) {
            try {
                BoardDefinition(gridType, cells)
            } catch (_: IllegalArgumentException) {
                errors.add(
                    BoardValidationError.DISCONNECTED_CELLS
                )
            }
        }

        return BoardValidationResult(
            errors = errors.toSet()
        )
    }
}