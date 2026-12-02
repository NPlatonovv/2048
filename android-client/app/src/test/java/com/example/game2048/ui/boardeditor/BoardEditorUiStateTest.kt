package com.example.game2048.ui.boardeditor

import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardValidationError
import org.junit.Assert.*
import org.junit.Test

class BoardEditorUiStateTest {

    @Test
    fun shouldHaveDefaultSquareGrid() {
        val state = BoardEditorUiState()

        assertEquals(
            GridType.SQUARE,
            state.gridType
        )

        assertEquals(81, state.availableCells.size)
        assertEquals(16, state.cellCount)
        assertEquals("", state.name)
    }

    @Test
    fun shouldHaveValidInitialShape() {
        val state = BoardEditorUiState()

        assertTrue(state.isShapeValid)
        assertTrue(state.shapeErrors.isEmpty())
    }

    @Test
    fun shouldDisableSavingWithoutName() {
        val state = BoardEditorUiState()

        assertFalse(state.canSave)

        assertTrue(
            BoardValidationError.EMPTY_NAME
                    in state.validation.errors
        )
    }

    @Test
    fun shouldAllowSavingValidBoard() {
        val state = BoardEditorUiState(
            name = "My Board"
        )

        assertTrue(state.canSave)
    }

    @Test
    fun shouldRejectEmptyBoard() {
        val state = BoardEditorUiState(
            name = "My Board",
            selectedCells = emptySet()
        )

        assertFalse(state.canSave)
        assertFalse(state.isShapeValid)

        assertTrue(
            BoardValidationError.TOO_FEW_CELLS
                    in state.shapeErrors
        )
    }

    @Test
    fun shouldRejectDisconnectedBoard() {
        val state = BoardEditorUiState(
            name = "My Board",
            selectedCells =
                EditorGrid.initialCells(GridType.SQUARE) +
                        CellPosition(8, 8)
        )

        assertFalse(state.canSave)
        assertFalse(state.isShapeValid)

        assertTrue(
            BoardValidationError.DISCONNECTED_CELLS
                    in state.shapeErrors
        )
    }

    @Test
    fun shouldRejectBoardOutsideEditorGrid() {
        val state = BoardEditorUiState(
            name = "My Board",
            selectedCells = (0..9).map {
                CellPosition(it, 0)
            }.toSet()
        )

        assertTrue(state.isShapeValid)
        assertFalse(state.canSave)
    }

    @Test
    fun shouldRejectTooManyCells() {
        val state = BoardEditorUiState(
            name = "My Board",
            selectedCells =
                EditorGrid.availableCells(GridType.SQUARE)
        )

        assertEquals(81, state.cellCount)
        assertFalse(state.canSave)

        assertTrue(
            BoardValidationError.TOO_MANY_CELLS
                    in state.shapeErrors
        )
    }

    @Test
    fun shouldAllowBoardWithHole() {
        val state = BoardEditorUiState(
            name = "Square Ring",
            selectedCells =
                EditorGrid.initialCells(GridType.SQUARE) -
                        CellPosition(3, 3)
        )

        assertEquals(15, state.cellCount)
        assertTrue(state.canSave)
        assertTrue(state.isShapeValid)
    }

    @Test
    fun shouldDisableSavingDuringSaving() {
        val state = BoardEditorUiState(
            name = "My Board",
            isSaving = true
        )

        assertFalse(state.canSave)
    }

    @Test
    fun shouldDisableSavingAfterSuccessfulSaving() {
        val state = BoardEditorUiState(
            name = "My Board",
            isSaved = true
        )

        assertFalse(state.canSave)
        assertFalse(state.hasUnsavedChanges)
    }

    @Test
    fun shouldHaveNoUnsavedChangesInitially() {
        val state = BoardEditorUiState()

        assertFalse(state.hasUnsavedChanges)
    }

    @Test
    fun shouldDetectNameChanges() {
        val state = BoardEditorUiState(
            name = "My Board"
        )

        assertTrue(state.hasUnsavedChanges)
    }

    @Test
    fun shouldDetectShapeChanges() {
        val state = BoardEditorUiState(
            selectedCells =
                EditorGrid.initialCells(GridType.SQUARE) -
                        CellPosition(2, 2)
        )

        assertTrue(state.hasUnsavedChanges)
    }

    @Test
    fun shouldRestoreCleanStateAfterRevertingChanges() {
        val state = BoardEditorUiState(
            name = "My Board",
            selectedCells = emptySet()
        )

        val restored = state.copy(
            name = "",
            selectedCells =
                EditorGrid.initialCells(GridType.SQUARE)
        )

        assertFalse(restored.hasUnsavedChanges)
    }

    @Test
    fun shouldHaveValidInitialHexagonalShape() {
        val state = BoardEditorUiState(
            gridType = GridType.HEXAGONAL
        )

        assertEquals(61, state.availableCells.size)
        assertEquals(19, state.cellCount)

        assertTrue(state.isShapeValid)
        assertFalse(state.canSave)
    }

    @Test
    fun shouldAllowSavingValidHexagonalBoard() {
        val state = BoardEditorUiState(
            name = "Honeycomb",
            gridType = GridType.HEXAGONAL
        )

        assertTrue(state.canSave)
        assertTrue(state.isShapeValid)
    }

    @Test
    fun shouldRejectDisconnectedHexagonalShape() {
        val state = BoardEditorUiState(
            name = "Disconnected Hexagon",
            gridType = GridType.HEXAGONAL,
            selectedCells =
                EditorGrid.initialCells(
                    GridType.HEXAGONAL
                ) + CellPosition(4, 0)
        )

        assertFalse(state.canSave)
        assertFalse(state.isShapeValid)

        assertTrue(
            BoardValidationError.DISCONNECTED_CELLS
                    in state.shapeErrors
        )
    }

    @Test
    fun shouldDetectChangesInInactiveShape() {
        val state = BoardEditorUiState(
            inactiveCells =
                EditorGrid.initialCells(
                    GridType.HEXAGONAL
                ) - CellPosition(0, 0)
        )

        assertTrue(state.hasUnsavedChanges)
    }
}

