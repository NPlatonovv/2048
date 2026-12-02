package com.example.game2048.navigation

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import com.example.game2048.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith


@RunWith(AndroidJUnit4::class)
class AppNavigationTest {

    @get:Rule
    val composeTestRule =
        createAndroidComposeRule<MainActivity>()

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
}