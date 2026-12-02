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
            .onNodeWithText("16 / 61")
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

    private fun launchEditor(
        onBack: () -> Unit = {}
    ) {
        repository = InMemoryBoardRepository()

        composeTestRule.setContent {
            val vm: BoardEditorViewModel =
                viewModel {
                    BoardEditorViewModel(repository)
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
                    onDismissError = vm::dismissError
                )
            }
        }

        composeTestRule.waitForIdle()
    }

    private fun enterName(name: String) {
        composeTestRule
            .onNodeWithTag("board_name")
            .performTextInput(name)
    }
}