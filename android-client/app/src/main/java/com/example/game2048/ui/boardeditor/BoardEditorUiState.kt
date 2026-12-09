package com.example.game2048.ui.boardeditor

import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardValidationError
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.CustomBoardValidator

data class BoardEditorUiState(
    val name: String = "",
    val gridType: GridType = GridType.SQUARE,
    val selectedCells: Set<CellPosition> =
        EditorGrid.initialCells(gridType),
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
    val inactiveCells: Set<CellPosition> =
        EditorGrid.initialCells(
            EditorGrid.otherGridType(gridType)
        ),
    val originalBoard: CustomBoard? = null,
    val isLoading: Boolean = false,
    val loadError: String? = null
) {
    val isEditing: Boolean
        get() = originalBoard != null

    val availableCells: Set<CellPosition>
        get() = EditorGrid.availableCells(gridType)

    val maxCells: Int
        get() = CustomBoardValidator.maxCells(gridType)

    val cellCount: Int
        get() = selectedCells.size

    val validation
        get() = CustomBoardValidator.validate(
            name = name,
            gridType = gridType,
            cells = selectedCells
        )

    val shapeErrors: Set<BoardValidationError>
        get() = validation.errors.filter {
            it != BoardValidationError.EMPTY_NAME &&
                    it != BoardValidationError.NAME_TOO_LONG
        }.toSet()

    val isShapeValid: Boolean
        get() = shapeErrors.isEmpty()

    val hasChangesToSave: Boolean
        get() {
            val original = originalBoard ?: return true

            return name.trim() != original.title ||
                    gridType != original.gridType ||
                    selectedCells != original.definition.cells
        }

    val canSave: Boolean
        get() = validation.isValid &&
                !isLoading &&
                loadError == null &&
                !isSaving &&
                !isSaved &&
                hasChangesToSave &&
                selectedCells.all {
                    it in availableCells
                }

    val hasUnsavedChanges: Boolean
        get() {
            if (isSaved || isLoading || loadError != null) {
                return false
            }

            val original = originalBoard

            return if (original == null) {
                name.isNotEmpty() ||
                        gridType != GridType.SQUARE ||
                        selectedCells !=
                        EditorGrid.initialCells(gridType) ||
                        inactiveCells !=
                        EditorGrid.initialCells(
                            EditorGrid.otherGridType(gridType)
                        )
            } else {
                name != original.title ||
                        gridType != original.gridType ||
                        selectedCells != initialCellsFor(gridType) ||
                        inactiveCells != initialCellsFor(
                    EditorGrid.otherGridType(gridType)
                )
            }
        }

    fun initialCellsFor(
        type: GridType
    ): Set<CellPosition> {
        val original = originalBoard

        return if (
            original != null &&
            original.gridType == type
        ) {
            original.definition.cells
        } else {
            EditorGrid.initialCells(type)
        }
    }

    companion object {

        fun fromDraft(
            board: CustomBoard
        ): BoardEditorUiState {
            require(board.isEditable) {
                "Only draft boards can be edited"
            }

            return BoardEditorUiState(
                name = board.title,
                gridType = board.gridType,
                selectedCells = board.definition.cells,
                originalBoard = board
            )
        }
    }
}