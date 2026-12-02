package com.example.game2048.domain.board

import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType

object CustomBoardValidator {

    const val MIN_CELLS = 7
    const val MAX_CELLS = 61
    const val MAX_NAME_LENGTH = 50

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

        if (cells.size > MAX_CELLS) {
            errors.add(
                BoardValidationError.TOO_MANY_CELLS
            )
        }

        if (cells.size in MIN_CELLS..MAX_CELLS) {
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