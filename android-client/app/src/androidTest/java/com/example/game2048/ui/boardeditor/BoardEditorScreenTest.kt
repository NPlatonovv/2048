package com.example.game2048.ui.boardeditor

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.core.CellPosition
import com.example.game2048.data.board.InMemoryBoardRepository
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.ui.theme.Game2048Theme
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.CustomBoard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BoardEditorScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var repository:
            InMemoryBoardRepository

    private lateinit var editorViewModel:
            BoardEditorViewModel

    @Test
    fun shouldApplySquarePresetAfterConfirmation() {
        launchEditor()
        composeTestRule.onNodeWithTag("board_presets").performScrollTo().performClick()
        composeTestRule.onNodeWithText("9 × 9", substring = false).performClick()
        composeTestRule.onNodeWithText("Apply", substring = false).performClick()
        composeTestRule.runOnIdle {
            assertEquals(81, editorViewModel.uiState.value.cellCount)
        }
    }

    @Test
    fun shouldKeepShapeWhenPresetReplacementCancelled() {
        launchEditor()
        composeTestRule.onNodeWithTag("board_presets").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Empty Board", substring = false).performClick()
        composeTestRule.onNodeWithText("Cancel", substring = false).performClick()
        composeTestRule.runOnIdle {
            assertEquals(16, editorViewModel.uiState.value.cellCount)
        }
    }

    @Test
    fun shouldDisplayEditor() {
        launchEditor()

        composeTestRule
            .onNodeWithText("Create Board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("board_name")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("square_editor_grid")
            .assertExists()

        composeTestRule
            .onNodeWithText("16 / 81")
            .assertExists()
    }

    @Test
    fun shouldDisableSavingInitially() {
        launchEditor()

        composeTestRule
            .onNodeWithText("Save Draft")
            .performScrollTo()
            .assertIsNotEnabled()
    }

    @Test
    fun shouldEnableSavingAfterEnteringName() {
        launchEditor()

        enterName("My Board")

        composeTestRule
            .onNodeWithText("Save Draft")
            .performScrollTo()
            .assertIsEnabled()
    }

    @Test
    fun shouldRemoveSelectedCell() {
        launchEditor()

        composeTestRule
            .onNodeWithTag("editor_cell_2_2")
            .performScrollTo()
            .assertIsSelected()
            .performClick()
            .assertIsNotSelected()

        composeTestRule.runOnIdle {
            assertEquals(
                15,
                editorViewModel.uiState.value.cellCount
            )

            assertFalse(
                CellPosition(2, 2) in
                        editorViewModel.uiState.value.selectedCells
            )
        }
    }

    @Test
    fun shouldAddUnselectedCell() {
        launchEditor()

        composeTestRule
            .onNodeWithTag("editor_cell_1_2")
            .performScrollTo()
            .assertIsNotSelected()
            .performClick()
            .assertIsSelected()

        composeTestRule.runOnIdle {
            assertEquals(
                17,
                editorViewModel.uiState.value.cellCount
            )
        }
    }

    @Test
    fun shouldRejectDisconnectedShape() {
        launchEditor()

        enterName("Disconnected Board")

        composeTestRule
            .onNodeWithTag("editor_cell_0_0")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("All cells must be connected.")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Save Draft")
            .performScrollTo()
            .assertIsNotEnabled()
    }

    @Test
    fun shouldClearSelectedCells() {
        launchEditor()

        composeTestRule
            .onNodeWithText("Clear")
            .performScrollTo()
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(
                editorViewModel.uiState.value
                    .selectedCells.isEmpty()
            )
        }

        composeTestRule
            .onNodeWithText("At least 7 cells required.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun shouldResetInitialShape() {
        launchEditor()

        composeTestRule
            .onNodeWithText("Clear")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Reset")
            .performScrollTo()
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals(
                16,
                editorViewModel.uiState.value.cellCount
            )

            assertTrue(
                editorViewModel.uiState.value.isShapeValid
            )
        }
    }

    @Test
    fun shouldDisplayBoardPreview() {
        launchEditor()

        composeTestRule
            .onNodeWithText("Preview")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithText("Board Preview")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("16 cells")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Close")
            .performClick()

        composeTestRule
            .onNodeWithText("Board Preview")
            .assertDoesNotExist()
    }

    @Test
    fun shouldSaveValidDraft() {
        launchEditor()

        enterName("My Custom Board")

        composeTestRule
            .onNodeWithText("Save Draft")
            .performScrollTo()
            .performClick()

        composeTestRule.waitUntil(
            timeoutMillis = 5000L
        ) {
            editorViewModel.uiState.value.isSaved
        }

        val boards = runBlocking {
            repository.boards.first()
        }

        assertEquals(1, boards.size)

        val board = boards.first()

        assertEquals("My Custom Board", board.title)
        assertEquals(16, board.cellCount)
        assertEquals(BoardStatus.DRAFT, board.status)
    }

    @Test
    fun shouldReturnWithoutConfirmationIfUnchanged() {
        var backInvoked = false

        launchEditor(
            onBack = {
                backInvoked = true
            }
        )

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(backInvoked)
        }
    }

    @Test
    fun shouldRequestConfirmationForUnsavedChanges() {
        launchEditor()

        enterName("Unsaved Board")

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule
            .onNodeWithText("Discard changes?")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Discard")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Cancel")
            .assertIsDisplayed()
    }

    @Test
    fun shouldPreserveChangesWhenExitIsCancelled() {
        launchEditor()

        enterName("Unsaved Board")

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule
            .onNodeWithText("Cancel")
            .performClick()

        composeTestRule
            .onNodeWithText("Discard changes?")
            .assertDoesNotExist()

        composeTestRule.runOnIdle {
            assertEquals(
                "Unsaved Board",
                editorViewModel.uiState.value.name
            )
        }
    }

    @Test
    fun shouldDiscardUnsavedChanges() {
        var backInvoked = false

        launchEditor(
            onBack = {
                backInvoked = true
            }
        )

        enterName("Unsaved Board")

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule
            .onNodeWithText("Discard")
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(backInvoked)
        }

        val boards = runBlocking {
            repository.boards.first()
        }

        assertTrue(boards.isEmpty())
    }

    @Test
    fun shouldSwitchToHexagonalGrid() {
        launchEditor()

        selectHexagonalGrid()

        composeTestRule
            .onNodeWithTag("hexagonal_editor_grid")
            .assertExists()

        composeTestRule
            .onNodeWithTag("square_editor_grid")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithText("19 / 61")
            .assertExists()

        composeTestRule.runOnIdle {
            val state = editorViewModel.uiState.value

            assertEquals(
                GridType.HEXAGONAL,
                state.gridType
            )

            assertEquals(19, state.cellCount)
            assertTrue(state.isShapeValid)
        }
    }

    @Test
    fun shouldRemoveHexagonalCellUsingTouch() {
        launchEditor()

        selectHexagonalGrid()

        composeTestRule
            .onNodeWithTag("editor_cell_0_0")
            .performScrollTo()
            .assertIsSelected()
            .performTouchInput {
                click(center)
            }
            .assertIsNotSelected()

        composeTestRule.runOnIdle {
            val state = editorViewModel.uiState.value

            assertEquals(18, state.cellCount)

            assertFalse(
                CellPosition(0, 0) in state.selectedCells
            )

            assertTrue(state.isShapeValid)
        }
    }

    @Test
    fun shouldAddHexagonalCellUsingTouch() {
        launchEditor()

        selectHexagonalGrid()

        composeTestRule
            .onNodeWithTag("editor_cell_3_0")
            .performScrollTo()
            .assertIsNotSelected()
            .performTouchInput {
                click(center)
            }
            .assertIsSelected()

        composeTestRule.runOnIdle {
            val state = editorViewModel.uiState.value

            assertEquals(20, state.cellCount)

            assertTrue(
                CellPosition(3, 0) in state.selectedCells
            )

            assertTrue(state.isShapeValid)
        }
    }

    @Test
    fun shouldPreserveBothShapesWhenSwitchingGridType() {
        launchEditor()

        enterName("My Board")

        composeTestRule
            .onNodeWithTag("editor_cell_2_2")
            .performScrollTo()
            .performClick()
            .assertIsNotSelected()

        selectHexagonalGrid()

        composeTestRule
            .onNodeWithTag("editor_cell_0_0")
            .performScrollTo()
            .performClick()
            .assertIsNotSelected()

        composeTestRule
            .onNodeWithText("Square")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithTag("editor_cell_2_2")
            .performScrollTo()
            .assertIsNotSelected()

        composeTestRule.runOnIdle {
            val state = editorViewModel.uiState.value

            assertEquals(15, state.cellCount)
            assertEquals("My Board", state.name)
        }

        selectHexagonalGrid()

        composeTestRule
            .onNodeWithTag("editor_cell_0_0")
            .performScrollTo()
            .assertIsNotSelected()

        composeTestRule.runOnIdle {
            val state = editorViewModel.uiState.value

            assertEquals(18, state.cellCount)
            assertEquals("My Board", state.name)
        }
    }

    @Test
    fun shouldClearAndResetHexagonalShape() {
        launchEditor()

        selectHexagonalGrid()

        composeTestRule
            .onNodeWithText("Clear")
            .performScrollTo()
            .performClick()

        composeTestRule.runOnIdle {
            val state = editorViewModel.uiState.value

            assertEquals(0, state.cellCount)
            assertFalse(state.isShapeValid)
        }

        composeTestRule
            .onNodeWithText("Reset")
            .performScrollTo()
            .performClick()

        composeTestRule.runOnIdle {
            val state = editorViewModel.uiState.value

            assertEquals(19, state.cellCount)
            assertTrue(state.isShapeValid)

            assertEquals(
                EditorGrid.initialCells(
                    GridType.HEXAGONAL
                ),
                state.selectedCells
            )
        }
    }

    @Test
    fun shouldRejectDisconnectedHexagonalShape() {
        launchEditor()

        enterName("Disconnected Board")

        selectHexagonalGrid()

        composeTestRule
            .onNodeWithTag("editor_cell_4_0")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("All cells must be connected.")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Save Draft")
            .performScrollTo()
            .assertIsNotEnabled()
    }

    @Test
    fun shouldDisplayHexagonalBoardPreview() {
        launchEditor()

        selectHexagonalGrid()

        composeTestRule
            .onNodeWithText("Preview")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithText("Board Preview")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("19 cells")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Close")
            .performClick()

        composeTestRule
            .onNodeWithText("Board Preview")
            .assertDoesNotExist()
    }

    @Test
    fun shouldSaveOnlyActiveHexagonalShape() {
        launchEditor()

        enterName("Honeycomb")

        selectHexagonalGrid()

        composeTestRule
            .onNodeWithTag("editor_cell_0_0")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Save Draft")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeTestRule.waitUntil(
            timeoutMillis = 5000L
        ) {
            editorViewModel.uiState.value.isSaved
        }

        val boards = runBlocking {
            repository.boards.first()
        }

        assertEquals(1, boards.size)

        val board = boards.first()

        assertEquals("Honeycomb", board.title)
        assertEquals(BoardStatus.DRAFT, board.status)
        assertEquals(GridType.HEXAGONAL, board.gridType)
        assertEquals(18, board.cellCount)

        assertFalse(
            board.definition.contains(
                CellPosition(0, 0)
            )
        )
    }

    @Test
    fun shouldOpenExistingDraftInEditor() {
        val board = createEditableDraft()

        launchEditor(existingBoard = board)

        composeTestRule
            .onNodeWithText("Edit Board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("board_name")
            .assertTextContains("Existing Board")

        composeTestRule
            .onNodeWithText("Save Changes")
            .performScrollTo()
            .assertIsNotEnabled()

        composeTestRule.runOnIdle {
            val state = editorViewModel.uiState.value

            assertTrue(state.isEditing)
            assertEquals(board.id, state.originalBoard?.id)
            assertEquals(board.definition.cells, state.selectedCells)
        }
    }

    @Test
    fun shouldOpenExistingHexagonalDraft() {
        val board = createEditableDraft(
            gridType = GridType.HEXAGONAL
        )

        launchEditor(existingBoard = board)

        composeTestRule
            .onNodeWithTag("hexagonal_editor_grid")
            .assertExists()

        composeTestRule
            .onNodeWithTag("square_editor_grid")
            .assertDoesNotExist()

        composeTestRule.runOnIdle {
            assertEquals(
                GridType.HEXAGONAL,
                editorViewModel.uiState.value.gridType
            )

            assertEquals(
                19,
                editorViewModel.uiState.value.cellCount
            )
        }
    }

    @Test
    fun shouldUpdateExistingDraftWithoutChangingId() {
        val original = createEditableDraft()

        launchEditor(existingBoard = original)

        composeTestRule
            .onNodeWithTag("board_name")
            .performTextReplacement("Updated Board")

        composeTestRule
            .onNodeWithText("Save Changes")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeTestRule.waitUntil(
            timeoutMillis = 5000L
        ) {
            editorViewModel.uiState.value.isSaved
        }

        val boards = runBlocking {
            repository.boards.first()
        }

        assertEquals(1, boards.size)
        assertEquals(original.id, boards.first().id)
        assertEquals("Updated Board", boards.first().title)

        assertEquals(
            original.definition.cells,
            boards.first().definition.cells
        )
    }

    @Test
    fun shouldSaveChangedDraftGridType() {
        val original = createEditableDraft()

        launchEditor(existingBoard = original)

        selectHexagonalGrid()

        composeTestRule
            .onNodeWithText("Save Changes")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeTestRule.waitUntil(
            timeoutMillis = 5000L
        ) {
            editorViewModel.uiState.value.isSaved
        }

        val boards = runBlocking {
            repository.boards.first()
        }

        assertEquals(1, boards.size)
        assertEquals(original.id, boards.first().id)

        assertEquals(
            GridType.HEXAGONAL,
            boards.first().gridType
        )

        assertEquals(19, boards.first().cellCount)
    }

    @Test
    fun shouldResetEditedDraftToOriginalShape() {
        val original = CustomBoard.createDraft(
            name = "Custom Shape",
            gridType = GridType.SQUARE,
            cells = EditorGrid.initialCells(GridType.SQUARE) -
                    CellPosition(3, 3)
        )

        launchEditor(existingBoard = original)

        composeTestRule
            .onNodeWithText("Clear")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Reset")
            .performScrollTo()
            .performClick()

        composeTestRule.runOnIdle {
            val state = editorViewModel.uiState.value

            assertEquals(15, state.cellCount)

            assertEquals(
                original.definition.cells,
                state.selectedCells
            )

            assertFalse(state.hasUnsavedChanges)
        }

        composeTestRule
            .onNodeWithText("Save Changes")
            .performScrollTo()
            .assertIsNotEnabled()
    }

    @Test
    fun shouldDiscardEditedDraftWithoutUpdatingRepository() {
        val original = createEditableDraft()

        var backInvoked = false

        launchEditor(
            existingBoard = original,
            onBack = {
                backInvoked = true
            }
        )

        composeTestRule
            .onNodeWithTag("board_name")
            .performTextReplacement("Unsaved Name")

        composeTestRule
            .onNodeWithText("Back")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Discard changes?")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Discard")
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(backInvoked)
        }

        val savedBoard = runBlocking {
            repository.findById(original.id)
        }

        assertSame(original, savedBoard)
        assertEquals("Existing Board", savedBoard?.title)
    }

    @Test
    fun shouldCloseUnchangedDraftWithoutConfirmation() {
        var backInvoked = false

        launchEditor(
            existingBoard = createEditableDraft(),
            onBack = {
                backInvoked = true
            }
        )

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(backInvoked)
        }

        composeTestRule
            .onNodeWithText("Discard changes?")
            .assertDoesNotExist()
    }

    @Test
    fun shouldDisplayErrorWhenDraftDoesNotExist() {
        launchEditor(
            draftId = "unknown-board-id"
        )

        composeTestRule
            .onNodeWithText("Board not found.")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Save Draft")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithText("Save Changes")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithText("Back")
            .assertIsDisplayed()
    }

    private fun launchEditor(
        onBack: () -> Unit = {},
        existingBoard: CustomBoard? = null,
        draftId: String? = existingBoard?.id
    ) {
        repository = InMemoryBoardRepository()

        if (existingBoard != null) {
            runBlocking {
                repository.saveDraft(existingBoard)
            }
        }

        composeTestRule.setContent {
            val vm: BoardEditorViewModel =
                viewModel {
                    BoardEditorViewModel(
                        repository = repository,
                        draftId = draftId
                    )
                }

            editorViewModel = vm

            val state by vm.uiState.collectAsState()

            Game2048Theme(darkTheme = false) {
                BoardEditorScreen(
                    uiState = state,
                    onNameChanged = vm::updateName,
                    onCellClick = vm::toggleCell,
                    onClear = vm::clearBoard,
                    onReset = vm::resetBoard,
                    onSave = vm::saveDraft,
                    onBack = onBack,
                    onDismissError = vm::dismissError,
                    onGridTypeChanged = vm::selectGridType,
                    onPresetSelected = vm::applyPreset
                )
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.waitUntil(
            timeoutMillis = 5000L
        ) {
            !editorViewModel.uiState.value.isLoading
        }
    }

    private fun selectHexagonalGrid() {
        composeTestRule
            .onNodeWithText("Hexagonal")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
    }

    private fun enterName(name: String) {
        composeTestRule
            .onNodeWithTag("board_name")
            .performTextInput(name)
    }

    private fun createEditableDraft(
        gridType: GridType = GridType.SQUARE
    ): CustomBoard {
        return CustomBoard.createDraft(
            name = "Existing Board",
            gridType = gridType,
            cells = EditorGrid.initialCells(gridType)
        )
    }
}