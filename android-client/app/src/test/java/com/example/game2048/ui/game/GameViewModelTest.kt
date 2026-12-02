package com.example.game2048.ui.game

import com.example.game2048.core.CellPosition
import com.example.game2048.core.Direction
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.core.TileSpawner
import com.example.game2048.domain.board.StandardBoard
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.Random

class GameViewModelTest {

    private lateinit var engine: GameEngine
    private lateinit var viewModel: GameViewModel

    @Before
    fun setUp() {
        engine = GameEngine(
            TileSpawner(Random(42))
        )

        viewModel = GameViewModel(engine)
    }

    @Test
    fun shouldHaveEmptyInitialState() {
        val state = viewModel.uiState.value

        assertNull(state.board)
        assertNull(state.gameState)
        assertNull(state.status)

        assertEquals(0L, state.score)

        assertFalse(state.canContinue)
        assertFalse(state.canUndo)
    }

    @Test
    fun shouldStartSquareGame() {
        val board = StandardBoard.SQUARE_4

        viewModel.startNewGame(board)

        val state = viewModel.uiState.value

        assertEquals(board, state.board)
        assertEquals(GameStatus.ACTIVE, state.status)
        assertEquals(0L, state.score)

        assertEquals(
            2,
            state.gameState!!.occupiedCellCount
        )

        assertTrue(state.canContinue)
        assertFalse(state.canUndo)
    }

    @Test
    fun shouldStartHexagonalGame() {
        viewModel.startNewGame(StandardBoard.HEX_19)

        val state = viewModel.uiState.value

        assertEquals(
            StandardBoard.HEX_19,
            state.board
        )

        assertEquals(
            19,
            state.gameState!!.board.cellCount
        )

        assertEquals(
            2,
            state.gameState.occupiedCellCount
        )

        assertTrue(state.canContinue)
    }

    @Test
    fun shouldUpdateStateAfterSuccessfulMove() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        moveAndComplete(Direction.LEFT)

        val state = viewModel.uiState.value

        assertEquals(4L, state.score)

        assertEquals(
            4L,
            state.gameState!!.getTileValue(
                CellPosition(0, 0)
            )
        )

        assertTrue(state.canUndo)
    }

    @Test
    fun shouldNotUpdateStateAfterUnsuccessfulMove() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 4L
            )
        )

        val before = viewModel.uiState.value

        moveAndComplete(Direction.LEFT)

        assertSame(
            before,
            viewModel.uiState.value
        )
    }

    @Test
    fun shouldIgnoreUnsupportedDirection() {
        viewModel.startNewGame(StandardBoard.SQUARE_4)

        val before = viewModel.uiState.value

        moveAndComplete(Direction.UPPER_LEFT)

        assertSame(
            before,
            viewModel.uiState.value
        )
    }

    @Test
    fun shouldIgnoreMoveBeforeGameStarts() {
        val before = viewModel.uiState.value

        moveAndComplete(Direction.LEFT)

        assertSame(
            before,
            viewModel.uiState.value
        )
    }

    @Test
    fun shouldRestoreStateAfterUndo() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        val before = engine.getState()

        moveAndComplete(Direction.LEFT)

        assertTrue(
            viewModel.uiState.value.canUndo
        )

        viewModel.undo()

        val state = viewModel.uiState.value

        assertSame(before, state.gameState)

        assertEquals(0L, state.score)

        assertFalse(state.canUndo)
    }

    @Test
    fun shouldRestartCurrentBoard() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        moveAndComplete(Direction.LEFT)

        viewModel.restartGame()

        val state = viewModel.uiState.value

        assertEquals(
            StandardBoard.SQUARE_4,
            state.board
        )

        assertEquals(0L, state.score)
        assertEquals(GameStatus.ACTIVE, state.status)

        assertEquals(
            2,
            state.gameState!!.occupiedCellCount
        )

        assertFalse(state.canUndo)
    }

    @Test
    fun shouldDetectVictory() {
        prepareVictoryCandidate()

        moveAndComplete(Direction.LEFT)

        val state = viewModel.uiState.value

        assertEquals(
            GameStatus.VICTORY,
            state.status
        )

        assertEquals(2048L, state.score)

        assertTrue(state.canContinue)

        assertFalse(state.canUndo)
    }

    @Test
    fun shouldContinueAfterVictory() {
        prepareVictoryCandidate()

        moveAndComplete(Direction.LEFT)

        viewModel.keepPlaying()

        val state = viewModel.uiState.value

        assertEquals(
            GameStatus.ACTIVE,
            state.status
        )

        assertTrue(
            state.gameState!!.isVictoryAchieved
        )

        assertTrue(state.canContinue)
    }

    @Test
    fun shouldFinishGameAfterVictory() {
        prepareVictoryCandidate()

        moveAndComplete(Direction.LEFT)

        viewModel.finishGame()

        val state = viewModel.uiState.value

        assertEquals(
            GameStatus.FINISHED,
            state.status
        )

        assertFalse(state.canContinue)
        assertFalse(state.canUndo)
    }

    @Test
    fun shouldHandleArithmeticOverflow() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            ),
            score = Long.MAX_VALUE
        )

        val before = engine.getState()

        moveAndComplete(Direction.LEFT)

        val state = viewModel.uiState.value

        assertNotNull(state.errorMessage)

        assertSame(
            before,
            engine.getState()
        )

        viewModel.dismissError()

        assertNull(
            viewModel.uiState.value.errorMessage
        )
    }

    @Test
    fun shouldUpdateBestScoreAfterSuccessfulMove() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        moveAndComplete(Direction.LEFT)

        val state = viewModel.uiState.value

        assertEquals(4L, state.score)
        assertEquals(4L, state.bestScore)
    }

    @Test
    fun shouldPreserveBestScoreAfterUndo() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        moveAndComplete(Direction.LEFT)

        viewModel.undo()

        val state = viewModel.uiState.value

        assertEquals(0L, state.score)
        assertEquals(4L, state.bestScore)
    }

    @Test
    fun shouldPreserveBestScoreAfterRestart() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        moveAndComplete(Direction.LEFT)

        viewModel.restartGame()

        val state = viewModel.uiState.value

        assertEquals(0L, state.score)
        assertEquals(4L, state.bestScore)
    }

    @Test
    fun shouldMaintainSeparateBestScoresForBoards() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        moveAndComplete(Direction.LEFT)

        assertEquals(
            4L,
            viewModel.uiState.value.bestScore
        )

        viewModel.startNewGame(
            StandardBoard.SQUARE_5
        )

        assertEquals(
            0L,
            viewModel.uiState.value.bestScore
        )

        viewModel.startNewGame(
            StandardBoard.SQUARE_4
        )

        assertEquals(
            4L,
            viewModel.uiState.value.bestScore
        )
    }

    @Test
    fun shouldUpdateBestScoreAfterRestoration() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 8L
            ),
            score = 100L
        )

        assertEquals(
            100L,
            viewModel.uiState.value.bestScore
        )
    }

    @Test
    fun shouldPauseActiveGame() {
        viewModel.startNewGame(
            StandardBoard.SQUARE_4
        )

        val before = viewModel.uiState.value.gameState

        viewModel.pauseGame()

        val state = viewModel.uiState.value

        assertTrue(state.isPaused)
        assertFalse(state.canMove)
        assertTrue(state.canContinue)

        assertSame(before, state.gameState)
    }

    @Test
    fun shouldResumePausedGame() {
        viewModel.startNewGame(
            StandardBoard.SQUARE_4
        )

        viewModel.pauseGame()
        viewModel.resumeGame()

        val state = viewModel.uiState.value

        assertFalse(state.isPaused)
        assertTrue(state.canMove)
    }

    @Test
    fun shouldIgnoreMovesDuringPause() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        viewModel.pauseGame()

        val before = viewModel.uiState.value

        moveAndComplete(Direction.LEFT)

        assertSame(
            before,
            viewModel.uiState.value
        )

        assertEquals(0L, before.score)
    }

    @Test
    fun shouldIgnoreUndoDuringPause() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        moveAndComplete(Direction.LEFT)

        viewModel.pauseGame()

        val before = viewModel.uiState.value

        viewModel.undo()

        assertSame(
            before,
            viewModel.uiState.value
        )

        assertEquals(4L, before.score)
        assertTrue(before.canUndo)
    }

    @Test
    fun shouldClearPauseAfterRestart() {
        viewModel.startNewGame(
            StandardBoard.SQUARE_4
        )

        viewModel.pauseGame()
        viewModel.restartGame()

        val state = viewModel.uiState.value

        assertFalse(state.isPaused)
        assertTrue(state.canMove)
        assertFalse(state.canUndo)
        assertEquals(0L, state.score)
    }

    @Test
    fun shouldNotPauseBeforeGameStarts() {
        viewModel.pauseGame()

        assertFalse(
            viewModel.uiState.value.isPaused
        )

        assertFalse(
            viewModel.uiState.value.canMove
        )
    }

    @Test
    fun shouldNotPauseDuringVictory() {
        prepareVictoryCandidate()

        moveAndComplete(Direction.LEFT)

        viewModel.pauseGame()

        val state = viewModel.uiState.value

        assertEquals(
            GameStatus.VICTORY,
            state.status
        )

        assertFalse(state.isPaused)
        assertFalse(state.canMove)
    }

    @Test
    fun shouldStartAnimationAfterSuccessfulMove() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        viewModel.move(Direction.LEFT)

        val state = viewModel.uiState.value

        assertTrue(state.isAnimating)
        assertFalse(state.canMove)
        assertNotNull(state.animation)

        val animation = state.animation!!

        assertEquals(2, animation.motions.size)

        assertTrue(
            CellPosition(0, 0) in animation.mergedCells
        )

        assertNotNull(animation.spawnedCell)
    }

    @Test
    fun shouldNotAnimateUnsuccessfulMove() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 4L
            )
        )

        viewModel.move(Direction.LEFT)

        assertFalse(
            viewModel.uiState.value.isAnimating
        )

        assertNull(
            viewModel.uiState.value.animation
        )
    }

    @Test
    fun shouldBlockGameActionsDuringAnimation() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        viewModel.move(Direction.LEFT)

        val before = viewModel.uiState.value

        viewModel.move(Direction.RIGHT)
        viewModel.undo()
        viewModel.pauseGame()

        assertSame(
            before,
            viewModel.uiState.value
        )
    }

    @Test
    fun shouldEnableMovementAfterAnimation() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        viewModel.move(Direction.LEFT)

        val before = viewModel.uiState.value
        val animation = before.animation!!

        viewModel.completeAnimation(animation)

        val after = viewModel.uiState.value

        assertFalse(after.isAnimating)
        assertTrue(after.canMove)
        assertTrue(after.canUndo)

        assertSame(
            before.gameState,
            after.gameState
        )
    }

    @Test
    fun shouldIgnoreOutdatedAnimationCompletion() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            )
        )

        viewModel.move(Direction.LEFT)

        val oldAnimation =
            viewModel.uiState.value.animation!!

        viewModel.completeAnimation(oldAnimation)

        viewModel.move(Direction.RIGHT)

        val before = viewModel.uiState.value

        assertTrue(before.isAnimating)

        viewModel.completeAnimation(oldAnimation)

        assertSame(
            before,
            viewModel.uiState.value
        )
    }

    private fun prepareVictoryCandidate() {
        prepareGame(
            tiles = mapOf(
                CellPosition(0, 0) to 1024L,
                CellPosition(1, 0) to 1024L
            )
        )
    }

    private fun prepareGame(
        tiles: Map<CellPosition, Long>,
        score: Long = 0L
    ) {
        val board = StandardBoard.SQUARE_4

        val state = GameState(
            board.definition,
            tiles,
            score,
            false,
            GameStatus.ACTIVE
        )

        viewModel.restoreGame(board, state)
    }

    private fun moveAndComplete(direction: Direction) {
        viewModel.move(direction)

        viewModel.uiState.value.animation?.let {
            viewModel.completeAnimation(it)
        }
    }
}