package com.example.game2048.navigation

import androidx.compose.ui.test.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game2048.data.board.InMemoryBoardRepository
import com.example.game2048.ui.boards.BoardsViewModel
import com.example.game2048.ui.theme.Game2048Theme
import org.junit.Before


@RunWith(AndroidJUnit4::class)
class AppNavigationTest {

    @get:Rule
    val composeTestRule =
        createComposeRule()

    @Before
    fun setUp() {
        val repository = InMemoryBoardRepository()

        composeTestRule.setContent {
            Game2048Theme(darkTheme = false) {

                val boardsViewModel: BoardsViewModel =
                    viewModel {
                        BoardsViewModel(
                            repository = repository
                        )
                    }

                AppNavigation(
                    boardsViewModel = boardsViewModel
                )
            }
        }
    }

    @Test
    fun shouldDisplayMainMenu() {
        composeTestRule
            .onNodeWithText("2048")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("New Game")
            .assertIsDisplayed()
            .assertIsEnabled()

        composeTestRule
            .onNodeWithText("Continue")
            .assertIsDisplayed()
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithText("Boards")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Leaderboard")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Settings")
            .assertIsDisplayed()
    }

    @Test
    fun shouldOpenBoardSelection() {
        openBoardSelection()

        composeTestRule
            .onNodeWithText("Play")
            .assertIsDisplayed()
            .assertIsEnabled()
    }

    @Test
    fun shouldStartNewGame() {
        startGame()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithContentDescription("Pause")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Undo")
            .assertIsDisplayed()
            .assertIsNotEnabled()
    }

    @Test
    fun shouldContinueUnfinishedGame() {
        startGame()

        returnToMainMenu()

        composeTestRule
            .onNodeWithText("Continue")
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithContentDescription("Pause")
            .assertIsEnabled()
    }

    @Test
    fun shouldRequestConfirmationBeforeReplacingGame() {
        startGame()

        returnToMainMenu()

        openBoardSelection()

        composeTestRule
            .onNodeWithText("Play")
            .performClick()

        composeTestRule
            .onNodeWithText("Start a new game?")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Cancel")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("New Game")
            .assertIsDisplayed()
    }

    @Test
    fun shouldCancelGameReplacement() {
        startGame()

        returnToMainMenu()

        openBoardSelection()

        composeTestRule
            .onNodeWithText("Play")
            .performClick()

        composeTestRule
            .onNodeWithText("Cancel")
            .performClick()

        composeTestRule
            .onNodeWithText("Start a new game?")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithText("Play")
            .assertIsDisplayed()
    }

    @Test
    fun shouldConfirmGameReplacement() {
        startGame()

        returnToMainMenu()

        openBoardSelection()

        composeTestRule
            .onNodeWithText("Play")
            .performClick()

        composeTestRule
            .onNodeWithText("New Game")
            .performClick()

        composeTestRule
            .onNodeWithText("Start a new game?")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Undo")
            .assertIsNotEnabled()
    }

    @Test
    fun shouldOpenBoardsScreen() {
        composeTestRule
            .onNodeWithText("Boards")
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithText("My Boards")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Browse Boards")
            .assertIsDisplayed()
    }

    @Test
    fun shouldReturnFromBoardsToMainMenu() {
        composeTestRule
            .onNodeWithText("Boards")
            .performClick()

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule
            .onNodeWithText("New Game")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("My Boards")
            .assertDoesNotExist()
    }

    @Test
    fun shouldPreserveUnfinishedGameWhenVisitingBoards() {
        startGame()

        returnToMainMenu()

        composeTestRule
            .onNodeWithText("Boards")
            .performClick()

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule
            .onNodeWithText("Continue")
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()
    }

    @Test
    fun shouldOpenBoardEditor() {
        composeTestRule
            .onNodeWithText("Boards")
            .performClick()

        composeTestRule
            .onNodeWithText("Create Board")
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithTag("board_name")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("square_editor_grid")
            .assertExists()
    }

    @Test
    fun shouldDisplaySavedDraftInMyBoards() {
        composeTestRule
            .onNodeWithText("Boards")
            .performClick()

        composeTestRule
            .onNodeWithText("Create Board")
            .performClick()

        composeTestRule
            .onNodeWithTag("board_name")
            .performTextInput("My Custom Board")

        composeTestRule
            .onNodeWithText("Save Draft")
            .performScrollTo()
            .performClick()

        composeTestRule.waitUntil(
            timeoutMillis = 5000L
        ) {
            composeTestRule
                .onAllNodesWithText("My Custom Board")
                .fetchSemanticsNodes()
                .isNotEmpty() &&
                    composeTestRule
                        .onAllNodesWithText("Draft")
                        .fetchSemanticsNodes()
                        .isNotEmpty()
        }

        composeTestRule
            .onNodeWithText("My Custom Board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Square · 16 cells")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Draft")
            .assertIsDisplayed()
    }

    @Test
    fun shouldOpenFreshEditorAfterDiscardingChanges() {
        composeTestRule
            .onNodeWithText("Boards")
            .performClick()

        composeTestRule
            .onNodeWithText("Create Board")
            .performClick()

        composeTestRule
            .onNodeWithTag("board_name")
            .performTextInput("Unsaved Board")

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule
            .onNodeWithText("Discard")
            .performClick()

        composeTestRule
            .onNodeWithText("No boards yet")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Create Board")
            .performClick()

        composeTestRule
            .onNodeWithTag("board_name")
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.EditableText,
                    AnnotatedString("")
                )
            )

        composeTestRule
            .onNodeWithText("16 / 61")
            .assertExists()

        composeTestRule
            .onNodeWithText("Save Draft")
            .performScrollTo()
            .assertIsNotEnabled()
    }

    @Test
    fun shouldDisplaySavedHexagonalDraftInMyBoards() {
        composeTestRule
            .onNodeWithText("Boards")
            .performClick()

        composeTestRule
            .onNodeWithText("Create Board")
            .performClick()

        composeTestRule
            .onNodeWithTag("board_name")
            .performTextInput("Honeycomb")

        composeTestRule
            .onNodeWithText("Hexagonal")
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
            composeTestRule
                .onAllNodesWithText(
                    "Hexagonal · 19 cells"
                )
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeTestRule
            .onNodeWithText("Honeycomb")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Hexagonal · 19 cells")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Draft")
            .assertIsDisplayed()
    }

    @Test
    fun shouldEditDraftFromMyBoards() {
        createDraftThroughEditor()

        composeTestRule
            .onNodeWithText("Edit")
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithText("Edit Board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("board_name")
            .performTextReplacement("Updated Custom Board")

        composeTestRule
            .onNodeWithText("Save Changes")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeTestRule.waitUntil(
            timeoutMillis = 5000L
        ) {
            composeTestRule
                .onAllNodesWithText("Updated Custom Board")
                .fetchSemanticsNodes()
                .isNotEmpty() &&
                    composeTestRule
                        .onAllNodesWithText("Draft")
                        .fetchSemanticsNodes()
                        .isNotEmpty()
        }

        composeTestRule
            .onNodeWithText("My Custom Board")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithText("Updated Custom Board")
            .assertIsDisplayed()

        composeTestRule
            .onAllNodesWithText("Draft")
            .assertCountEquals(1)
    }

    @Test
    fun shouldRequestDraftDeletionConfirmation() {
        createDraftThroughEditor()

        composeTestRule
            .onNodeWithText("Delete")
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithText("Delete board?")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("confirm_delete_board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Cancel")
            .assertIsDisplayed()
    }

    @Test
    fun shouldPreserveDraftWhenDeletionIsCancelled() {
        createDraftThroughEditor()

        composeTestRule
            .onNodeWithText("Delete")
            .performClick()

        composeTestRule
            .onNodeWithText("Cancel")
            .performClick()

        composeTestRule
            .onNodeWithText("Delete board?")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithText("My Custom Board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Draft")
            .assertIsDisplayed()
    }

    @Test
    fun shouldRemoveDraftAfterDeletionConfirmation() {
        createDraftThroughEditor()

        composeTestRule
            .onNodeWithText("Delete")
            .performClick()

        composeTestRule
            .onNodeWithTag("confirm_delete_board")
            .performClick()

        composeTestRule.waitUntil(
            timeoutMillis = 5000L
        ) {
            composeTestRule
                .onAllNodesWithText("No boards yet")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeTestRule
            .onNodeWithText("My Custom Board")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithText("Delete board?")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithText("No boards yet")
            .assertIsDisplayed()
    }

    @Test
    fun shouldDisablePlayWhenCustomBoardListIsEmpty() {
        composeTestRule
            .onNodeWithText("New Game")
            .performClick()

        composeTestRule
            .onNodeWithText("Custom")
            .performClick()

        composeTestRule
            .onNodeWithText("No custom boards yet")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Play")
            .assertIsNotEnabled()
    }

    @Test
    fun shouldStartCustomBoardFromMyBoards() {
        createDraftThroughEditor(
            name = "My Custom Board"
        )

        composeTestRule
            .onNodeWithText("Play")
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("My Custom Board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Undo")
            .assertIsNotEnabled()
    }

    @Test
    fun shouldStartCustomBoardFromSelectionScreen() {
        createDraftThroughEditor(
            name = "My Custom Board"
        )

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule
            .onNodeWithText("New Game")
            .performClick()

        composeTestRule
            .onNodeWithText("Custom")
            .performClick()

        composeTestRule
            .onNodeWithText("My Custom Board")
            .assertIsDisplayed()
            .performClick()

        composeTestRule
            .onNodeWithText("Play")
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("My Custom Board")
            .assertIsDisplayed()
    }

    @Test
    fun shouldStartCustomHexagonalBoard() {
        composeTestRule
            .onNodeWithText("Boards")
            .performClick()

        composeTestRule
            .onNodeWithText("Create Board")
            .performClick()

        composeTestRule
            .onNodeWithTag("board_name")
            .performTextInput("Honeycomb")

        composeTestRule
            .onNodeWithText("Hexagonal")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Save Draft")
            .performScrollTo()
            .performClick()

        composeTestRule.waitUntil(
            timeoutMillis = 5000L
        ) {
            composeTestRule
                .onAllNodesWithText("Draft")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeTestRule
            .onNodeWithText("Hexagonal · 19 cells")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Play")
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Honeycomb")
            .assertIsDisplayed()
    }

    @Test
    fun shouldRequestConfirmationBeforeStartingCustomBoard() {
        startGame()

        returnToMainMenu()

        createDraftThroughEditor(
            name = "My Custom Board"
        )

        composeTestRule
            .onNodeWithText("Play")
            .performClick()

        composeTestRule
            .onNodeWithText("Start a new game?")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Cancel")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("New Game")
            .assertIsDisplayed()
    }

    @Test
    fun shouldPreserveExistingGameWhenReplacementIsCancelled() {
        startGame()

        returnToMainMenu()

        createDraftThroughEditor(
            name = "My Custom Board"
        )

        composeTestRule
            .onNodeWithText("Play")
            .performClick()

        composeTestRule
            .onNodeWithText("Cancel")
            .performClick()

        composeTestRule
            .onNodeWithText("Start a new game?")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule
            .onNodeWithText("Continue")
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("My Custom Board")
            .assertDoesNotExist()
    }

    @Test
    fun shouldPreserveUnfinishedCustomGameAfterDraftDeletion() {
        createDraftThroughEditor(
            name = "My Custom Board"
        )

        composeTestRule
            .onNodeWithText("Play")
            .performClick()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()

        returnToMainMenu()

        composeTestRule
            .onNodeWithText("Boards")
            .performClick()

        composeTestRule
            .onNodeWithText("Delete")
            .performClick()

        composeTestRule
            .onNodeWithTag("confirm_delete_board")
            .performClick()

        composeTestRule.waitUntil(
            timeoutMillis = 5000L
        ) {
            composeTestRule
                .onAllNodesWithText("No boards yet")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule
            .onNodeWithText("Continue")
            .assertIsEnabled()
            .performClick()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("My Custom Board")
            .assertIsDisplayed()
    }

    @Test
    fun shouldStartCustomBoardAfterReplacementConfirmation() {
        startGame()

        returnToMainMenu()

        createDraftThroughEditor(
            name = "My Custom Board"
        )

        composeTestRule
            .onNodeWithText("Play")
            .performClick()

        composeTestRule
            .onNodeWithText("Start a new game?")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("New Game")
            .performClick()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("My Custom Board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Undo")
            .assertIsNotEnabled()
    }

    private fun openBoardSelection() {
        composeTestRule
            .onNodeWithText("New Game")
            .performClick()
    }

    private fun startGame() {
        openBoardSelection()

        composeTestRule
            .onNodeWithText("Play")
            .performClick()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()
    }

    private fun returnToMainMenu() {
        composeTestRule
            .onNodeWithContentDescription("Pause")
            .performClick()

        composeTestRule
            .onNodeWithText("Main Menu")
            .performClick()
    }

    private fun createDraftThroughEditor(
        name: String = "My Custom Board"
    ) {
        composeTestRule
            .onNodeWithText("Boards")
            .performClick()

        composeTestRule
            .onNodeWithText("Create Board")
            .performClick()

        composeTestRule
            .onNodeWithTag("board_name")
            .performTextInput(name)

        composeTestRule
            .onNodeWithText("Save Draft")
            .performScrollTo()
            .performClick()

        composeTestRule.waitUntil(
            timeoutMillis = 5000L
        ) {
            composeTestRule
                .onAllNodesWithText("Draft")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }
}