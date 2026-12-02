package com.example.game2048.ui.game

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.core.TileSpawner
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.ui.theme.Game2048Theme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Random

@RunWith(AndroidJUnit4::class)
class GameScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var viewModel: GameViewModel

    @Test
    fun shouldDisplayGameBoard() {
        launchGame()

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("2048")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("SCORE")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("BEST")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Undo")
            .assertIsDisplayed()
            .assertIsNotEnabled()
    }

    @Test
    fun shouldOpenPauseDialog() {
        launchGame()

        openPauseDialog()

        composeTestRule
            .onNodeWithText("Paused")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Resume")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Restart")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Main Menu")
            .assertIsDisplayed()

        composeTestRule.runOnIdle {
            assertTrue(
                viewModel.uiState.value.isPaused
            )
        }
    }

    @Test
    fun shouldResumeGame() {
        launchGame()

        openPauseDialog()

        composeTestRule
            .onNodeWithText("Resume")
            .performClick()

        composeTestRule
            .onNodeWithText("Paused")
            .assertDoesNotExist()

        composeTestRule.runOnIdle {
            assertFalse(
                viewModel.uiState.value.isPaused
            )

            assertTrue(
                viewModel.uiState.value.canMove
            )
        }
    }

    @Test
    fun shouldRequestRestartConfirmation() {
        launchGame()

        openPauseDialog()

        composeTestRule
            .onNodeWithText("Restart")
            .performClick()

        composeTestRule
            .onNodeWithText("Restart game?")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Cancel")
            .assertIsDisplayed()
    }

    @Test
    fun shouldCancelRestartAndPreserveGame() {
        launchGame(
            score = 100L
        )

        val before = viewModel.uiState.value.gameState

        openPauseDialog()

        composeTestRule
            .onNodeWithText("Restart")
            .performClick()

        composeTestRule
            .onNodeWithText("Cancel")
            .performClick()

        composeTestRule
            .onNodeWithText("Paused")
            .assertIsDisplayed()

        composeTestRule.runOnIdle {
            val state = viewModel.uiState.value

            assertSame(before, state.gameState)
            assertEquals(100L, state.score)
            assertTrue(state.isPaused)
        }
    }

    @Test
    fun shouldRestartGameAfterConfirmation() {
        launchGame(
            score = 100L
        )

        openPauseDialog()

        composeTestRule
            .onNodeWithText("Restart")
            .performClick()

        composeTestRule
            .onNodeWithText("Restart")
            .performClick()

        composeTestRule
            .onNodeWithText("Paused")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithText("Restart game?")
            .assertDoesNotExist()

        composeTestRule.runOnIdle {
            val state = viewModel.uiState.value

            assertEquals(0L, state.score)
            assertEquals(100L, state.bestScore)
            assertFalse(state.isPaused)
            assertFalse(state.canUndo)

            assertEquals(
                2,
                state.gameState!!.occupiedCellCount
            )
        }
    }

    @Test
    fun shouldMoveTilesAfterSwipe() {
        launchGame()

        swipeLeft()

        composeTestRule.waitForIdle()

        composeTestRule.runOnIdle {
            val state = viewModel.uiState.value

            assertEquals(4L, state.score)

            assertEquals(
                4L,
                state.gameState!!.getTileValue(
                    CellPosition(0, 0)
                )
            )

            assertFalse(state.isAnimating)
            assertTrue(state.canUndo)
        }

        composeTestRule
            .onNodeWithText("Undo")
            .assertIsEnabled()
    }

    @Test
    fun shouldIgnoreTapOnGameBoard() {
        launchGame()

        val before = viewModel.uiState.value

        composeTestRule
            .onNodeWithTag("game_board")
            .performTouchInput {
                click()
            }

        composeTestRule.runOnIdle {
            assertSame(
                before,
                viewModel.uiState.value
            )
        }
    }

    @Test
    fun shouldUndoSuccessfulMove() {
        launchGame()

        val before = viewModel.uiState.value.gameState

        swipeLeft()

        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithText("Undo")
            .assertIsEnabled()
            .performClick()

        composeTestRule.runOnIdle {
            val state = viewModel.uiState.value

            assertSame(before, state.gameState)
            assertEquals(0L, state.score)
            assertEquals(4L, state.bestScore)
            assertFalse(state.canUndo)
        }

        composeTestRule
            .onNodeWithText("Undo")
            .assertIsNotEnabled()
    }

    @Test
    fun shouldDisplayVictoryDialog() {
        launchVictoryCandidate()

        swipeLeft()

        composeTestRule
            .onNodeWithText("You win!")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Keep Playing")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Finish Game")
            .assertIsDisplayed()

        composeTestRule.runOnIdle {
            val state = viewModel.uiState.value

            assertEquals(
                GameStatus.VICTORY,
                state.status
            )

            assertFalse(state.isAnimating)
            assertFalse(state.canMove)
        }
    }

    @Test
    fun shouldKeepPlayingAfterVictory() {
        launchVictoryCandidate()

        swipeLeft()

        composeTestRule
            .onNodeWithText("Keep Playing")
            .performClick()

        composeTestRule
            .onNodeWithText("You win!")
            .assertDoesNotExist()

        composeTestRule.runOnIdle {
            val state = viewModel.uiState.value

            assertEquals(
                GameStatus.ACTIVE,
                state.status
            )

            assertTrue(state.canMove)

            assertTrue(
                state.gameState!!.isVictoryAchieved
            )
        }
    }

    @Test
    fun shouldFinishGameAfterVictory() {
        launchVictoryCandidate()

        swipeLeft()

        composeTestRule
            .onNodeWithText("Finish Game")
            .performClick()

        composeTestRule
            .onNodeWithText("Game Finished")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Send Results")
            .assertIsDisplayed()
            .assertIsNotEnabled()

        composeTestRule.runOnIdle {
            val state = viewModel.uiState.value

            assertEquals(
                GameStatus.FINISHED,
                state.status
            )

            assertFalse(state.canContinue)
            assertFalse(state.canMove)
        }
    }

    @Test
    fun shouldDisplayGameOverDialog() {
        val board = StandardBoard.SQUARE_3

        val tiles = mapOf(
            CellPosition(0, 0) to 2L,
            CellPosition(2, 0) to 2L,

            CellPosition(0, 1) to 8L,
            CellPosition(1, 1) to 16L,
            CellPosition(2, 1) to 32L,

            CellPosition(0, 2) to 16L,
            CellPosition(1, 2) to 32L,
            CellPosition(2, 2) to 64L
        )

        val engine = GameEngine(
            TileSpawner(Random(42))
        )

        val gameOverState = GameState(
            board.definition,
            tiles + (
                    CellPosition(1, 0) to 4L
                    ),
            100L,
            false,
            GameStatus.GAME_OVER
        )

        viewModel = GameViewModel(engine)

        composeTestRule.setContent {
            Game2048Theme(darkTheme = false) {
                GameScreen(
                    uiState = GameUiState(
                        board = board,
                        gameState = gameOverState,
                        bestScore = 100L
                    ),
                    onMove = {},
                    onUndo = {},
                    onPause = {},
                    onResume = {},
                    onRestart = {},
                    onNewGame = {},
                    onKeepPlaying = {},
                    onFinishGame = {},
                    onMainMenu = {},
                    onDismissError = {},
                    onAnimationFinished = {}
                )
            }
        }

        composeTestRule
            .onNodeWithText("Game Over")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("New Game")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Send Results")
            .assertIsDisplayed()
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithText("Main Menu")
            .assertIsDisplayed()
    }

    @Test
    fun shouldDisplayHexagonalBoard() {
        launchGame(
            board = StandardBoard.HEX_19,
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        composeTestRule
            .onNodeWithTag("game_board")
            .assertIsDisplayed()

        composeTestRule.runOnIdle {
            assertEquals(
                19,
                viewModel.uiState.value
                    .gameState!!.board.cellCount
            )
        }
    }

    @Test
    fun shouldMoveHexagonalTilesAfterDiagonalSwipe() {
        launchGame(
            board = StandardBoard.HEX_19,
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(0, 1) to 2L
            )
        )

        composeTestRule
            .onNodeWithTag("game_board")
            .performTouchInput {
                swipe(
                    start = Offset(
                        width * 0.75f,
                        height * 0.85f
                    ),
                    end = Offset(
                        width * 0.25f,
                        height * 0.15f
                    ),
                    durationMillis = 200L
                )
            }

        composeTestRule.waitForIdle()

        composeTestRule.runOnIdle {
            val state = viewModel.uiState.value

            assertEquals(4L, state.score)

            assertEquals(
                4L,
                state.gameState!!.getTileValue(
                    CellPosition(0, -2)
                )
            )

            assertFalse(state.isAnimating)
            assertTrue(state.canUndo)
        }
    }

    private fun launchGame(
        board: StandardBoard = StandardBoard.SQUARE_4,
        tiles: Map<CellPosition, Long> = mapOf(
            CellPosition(0, 0) to 2L,
            CellPosition(1, 0) to 2L
        ),
        score: Long = 0L
    ) {
        val engine = GameEngine(
            TileSpawner(Random(42))
        )

        viewModel = GameViewModel(engine)

        val state = GameState(
            board.definition,
            tiles,
            score,
            false,
            GameStatus.ACTIVE
        )

        viewModel.restoreGame(
            board,
            state
        )

        composeTestRule.setContent {
            val uiState by viewModel.uiState
                .collectAsState()

            Game2048Theme(darkTheme = false) {
                GameScreen(
                    uiState = uiState,
                    onMove = viewModel::move,
                    onUndo = viewModel::undo,
                    onPause = viewModel::pauseGame,
                    onResume = viewModel::resumeGame,
                    onRestart = viewModel::restartGame,
                    onNewGame = {},
                    onKeepPlaying = viewModel::keepPlaying,
                    onFinishGame = viewModel::finishGame,
                    onMainMenu = {},
                    onDismissError = viewModel::dismissError,
                    onAnimationFinished =
                        viewModel::completeAnimation
                )
            }
        }
    }

    private fun launchVictoryCandidate() {
        launchGame(
            tiles = mapOf(
                CellPosition(0, 0) to 1024L,
                CellPosition(1, 0) to 1024L
            )
        )
    }

    private fun openPauseDialog() {
        composeTestRule
            .onNodeWithContentDescription("Pause")
            .performClick()
    }

    private fun swipeLeft() {
        composeTestRule
            .onNodeWithTag("game_board")
            .performTouchInput {
                swipeLeft()
            }
    }
}