package com.example.game2048.ui.boards

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.ui.theme.Game2048Theme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BoardsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun shouldDisplayBoardsScreen() {
        launchScreen()

        composeTestRule
            .onNodeWithText("Boards")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("My Boards")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Browse Boards")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Create Board")
            .assertIsDisplayed()
    }

    @Test
    fun shouldSelectMyBoardsByDefault() {
        launchScreen()

        composeTestRule
            .onNodeWithText("My Boards")
            .assertIsSelected()

        composeTestRule
            .onNodeWithText("Browse Boards")
            .assertIsNotSelected()
    }

    @Test
    fun shouldDisplayEmptyMyBoardsState() {
        launchScreen()

        composeTestRule
            .onNodeWithText("No boards yet")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText(
                "Create your first custom board."
            )
            .assertIsDisplayed()
    }

    @Test
    fun shouldSwitchToBrowseBoards() {
        launchScreen()

        composeTestRule
            .onNodeWithText("Browse Boards")
            .performClick()
            .assertIsSelected()

        composeTestRule
            .onNodeWithText("Community boards")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Create Board")
            .assertDoesNotExist()
    }

    @Test
    fun shouldReturnToMyBoards() {
        launchScreen()

        composeTestRule
            .onNodeWithText("Browse Boards")
            .performClick()

        composeTestRule
            .onNodeWithText("My Boards")
            .performClick()
            .assertIsSelected()

        composeTestRule
            .onNodeWithText("Create Board")
            .assertIsDisplayed()
    }

    @Test
    fun shouldDisplayDraftCard() {
        val board = createDraft()

        launchScreen(
            boards = listOf(board)
        )

        composeTestRule
            .onNodeWithText("My Board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Square · 9 cells")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Draft")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Play")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Edit")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Delete")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Publish")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithText("Hide")
            .assertDoesNotExist()
    }

    @Test
    fun shouldDisableUnavailableActions() {
        launchScreen(
            boards = listOf(createDraft())
        )

        composeTestRule
            .onNodeWithText("Create Board")
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithText("Play")
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithText("Edit")
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithText("Delete")
            .assertIsNotEnabled()
    }

    @Test
    fun shouldInvokeCreateBoardAction() {
        var invoked = false

        launchScreen(
            onCreateBoard = {
                invoked = true
            }
        )

        composeTestRule
            .onNodeWithText("Create Board")
            .assertIsEnabled()
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(invoked)
        }
    }

    @Test
    fun shouldInvokePlayActionWithSelectedBoard() {
        val board = createDraft()

        var selectedBoard: CustomBoard? = null

        launchScreen(
            boards = listOf(board),
            onPlay = {
                selectedBoard = it
            }
        )

        composeTestRule
            .onNodeWithText("Play")
            .assertIsEnabled()
            .performClick()

        composeTestRule.runOnIdle {
            assertSame(board, selectedBoard)
        }
    }

    @Test
    fun shouldInvokeEditActionWithSelectedBoard() {
        val board = createDraft()

        var selectedBoard: CustomBoard? = null

        launchScreen(
            boards = listOf(board),
            onEdit = {
                selectedBoard = it
            }
        )

        composeTestRule
            .onNodeWithText("Edit")
            .assertIsEnabled()
            .performClick()

        composeTestRule.runOnIdle {
            assertSame(board, selectedBoard)
        }
    }

    @Test
    fun shouldInvokeDeleteActionWithSelectedBoard() {
        val board = createDraft()

        var selectedBoard: CustomBoard? = null

        launchScreen(
            boards = listOf(board),
            onDelete = {
                selectedBoard = it
            }
        )

        composeTestRule
            .onNodeWithText("Delete")
            .assertIsEnabled()
            .performClick()

        composeTestRule.runOnIdle {
            assertSame(board, selectedBoard)
        }
    }

    @Test
    fun shouldInvokeBackAction() {
        var invoked = false

        launchScreen(
            onBack = {
                invoked = true
            }
        )

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(invoked)
        }
    }

    private fun launchScreen(
        boards: List<CustomBoard> = emptyList(),
        onCreateBoard: (() -> Unit)? = null,
        onPlay: ((CustomBoard) -> Unit)? = null,
        onEdit: ((CustomBoard) -> Unit)? = null,
        onDelete: ((CustomBoard) -> Unit)? = null,
        onBack: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            var selectedTab by remember {
                mutableStateOf(BoardsTab.MY_BOARDS)
            }

            Game2048Theme(darkTheme = false) {
                BoardsScreen(
                    uiState = BoardsUiState(
                        selectedTab = selectedTab,
                        myBoards = boards
                    ),
                    onTabSelected = {
                        selectedTab = it
                    },
                    onBack = onBack,
                    onCreateBoard = onCreateBoard,
                    onPlay = onPlay,
                    onEdit = onEdit,
                    onDelete = onDelete
                )
            }
        }
    }

    private fun createDraft(): CustomBoard {
        return CustomBoard.createDraft(
            name = "My Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )
    }
}