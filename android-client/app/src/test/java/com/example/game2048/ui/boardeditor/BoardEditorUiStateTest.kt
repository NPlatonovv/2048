package com.example.game2048.ui.boardeditor

import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardValidationError
import com.example.game2048.domain.board.CustomBoard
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

        assertFalse(state.isShapeValid)
        assertFalse(state.canSave)
        assertTrue(BoardValidationError.INVALID_CELL_POSITION in state.shapeErrors)
    }

    @Test
    fun shouldAllowMaximumSquareBoard() {
        val state = BoardEditorUiState(
            name = "My Board",
            selectedCells =
                EditorGrid.availableCells(GridType.SQUARE)
        )

        assertEquals(81, state.cellCount)
        assertEquals(81, state.maxCells)
        assertTrue(state.canSave)
        assertTrue(state.isShapeValid)
    }

    @Test
    fun shouldAllowMaximumHexagonalBoard() {
        val state = BoardEditorUiState(
            name = "My Board",
            gridType = GridType.HEXAGONAL,
            selectedCells = EditorGrid.availableCells(GridType.HEXAGONAL)
        )
        assertEquals(61, state.maxCells)
        assertEquals(61, state.cellCount)
        assertTrue(state.canSave)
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

    @Test
    fun shouldInitializeEditorFromExistingDraft() {
        val board = createExistingDraft()

        val state = BoardEditorUiState.fromDraft(board)

        assertTrue(state.isEditing)
        assertSame(board, state.originalBoard)
        assertEquals(board.title, state.name)
        assertEquals(board.gridType, state.gridType)
        assertEquals(
            board.definition.cells,
            state.selectedCells
        )
    }

    @Test
    fun shouldHaveNoUnsavedChangesForUnmodifiedDraft() {
        val state = BoardEditorUiState.fromDraft(
            createExistingDraft()
        )

        assertFalse(state.hasUnsavedChanges)
        assertFalse(state.hasChangesToSave)
        assertFalse(state.canSave)
    }

    @Test
    fun shouldAllowSavingRenamedDraft() {
        val state = BoardEditorUiState.fromDraft(
            createExistingDraft()
        ).copy(
            name = "Updated Board"
        )

        assertTrue(state.hasUnsavedChanges)
        assertTrue(state.hasChangesToSave)
        assertTrue(state.canSave)
    }

    @Test
    fun shouldAllowSavingModifiedDraftGeometry() {
        val state = BoardEditorUiState.fromDraft(
            createExistingDraft()
        ).copy(
            selectedCells =
                EditorGrid.initialCells(GridType.SQUARE) -
                        CellPosition(2, 2)
        )

        assertEquals(15, state.cellCount)
        assertTrue(state.hasUnsavedChanges)
        assertTrue(state.canSave)
    }

    @Test
    fun shouldRestoreOriginalShapeForEditedDraft() {
        val board = CustomBoard.createDraft(
            name = "Custom Shape",
            gridType = GridType.SQUARE,
            cells = EditorGrid.initialCells(GridType.SQUARE) -
                    CellPosition(3, 3)
        )

        val state = BoardEditorUiState.fromDraft(board)

        assertEquals(
            board.definition.cells,
            state.initialCellsFor(GridType.SQUARE)
        )

        assertEquals(
            15,
            state.initialCellsFor(GridType.SQUARE).size
        )

        assertEquals(
            19,
            state.initialCellsFor(GridType.HEXAGONAL).size
        )
    }

    @Test
    fun shouldDisableSavingAfterRevertingDraftChanges() {
        val original = createExistingDraft()

        val modified = BoardEditorUiState
            .fromDraft(original)
            .copy(
                name = "Updated Board",
                selectedCells = emptySet()
            )

        val restored = modified.copy(
            name = original.title,
            selectedCells = original.definition.cells
        )

        assertFalse(restored.hasUnsavedChanges)
        assertFalse(restored.canSave)
    }

    @Test
    fun shouldDisableSavingWhileDraftIsLoading() {
        val state = BoardEditorUiState(
            name = "My Board",
            isLoading = true
        )

        assertFalse(state.canSave)
        assertFalse(state.hasUnsavedChanges)
    }

    @Test
    fun shouldDisableSavingAfterDraftLoadingFailure() {
        val state = BoardEditorUiState(
            name = "My Board",
            loadError = "Board not found."
        )

        assertFalse(state.canSave)
        assertFalse(state.hasUnsavedChanges)
    }

    private fun createExistingDraft(): CustomBoard {
        return CustomBoard.createDraft(
            name = "My Board",
            gridType = GridType.SQUARE,
            cells = EditorGrid.initialCells(
                GridType.SQUARE
            )
        )
    }
}

