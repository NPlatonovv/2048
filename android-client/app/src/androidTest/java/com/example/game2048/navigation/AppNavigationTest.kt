package com.example.game2048.navigation

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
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