package com.example.game2048.ui.game

import androidx.lifecycle.ViewModel
import com.example.game2048.core.Direction
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.domain.board.BoardRecordKey
import com.example.game2048.domain.board.PlayableBoard
import com.example.game2048.ui.game.animation.MoveAnimation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GameViewModel(
    private val engine: GameEngine = GameEngine()
) : ViewModel() {

    private val bestScores =
        mutableMapOf<BoardRecordKey, Long>()

    private val _uiState = MutableStateFlow(
        GameUiState()
    )

    val uiState: StateFlow<GameUiState> =
        _uiState.asStateFlow()

    fun startNewGame(board: PlayableBoard) {
        engine.startNewGame(board.definition)

        publishState(board = board)
    }

    fun restartGame() {
        val board = _uiState.value.board ?: return

        startNewGame(board)
    }

    fun move(direction: Direction) {
        val state = _uiState.value

        if (!state.canMove) {
            return
        }

        val board = state.board ?: return

        if (!board.gridType.supports(direction)) {
            return
        }

        try {
            if (engine.move(direction)) {
                val animation =
                    engine.lastMoveResult?.let {
                        MoveAnimation(
                            result = it,
                            state = engine.getState()
                        )
                    }

                publishState(
                    animation = animation
                )
            }
        } catch (_: ArithmeticException) {
            _uiState.value = state.copy(
                errorMessage =
                    "Game value limit reached."
            )
        }
    }

    fun undo() {
        if (!_uiState.value.canMove) {
            return
        }

        if (engine.undo()) {
            publishState()
        }
    }

    fun pauseGame() {
        val state = _uiState.value

        if (!state.canMove) {
            return
        }

        _uiState.value = state.copy(
            isPaused = true
        )
    }

    fun resumeGame() {
        val state = _uiState.value

        if (!state.isPaused) {
            return
        }

        _uiState.value = state.copy(
            isPaused = false
        )
    }

    fun keepPlaying() {
        if (
            !engine.hasGame() ||
            _uiState.value.isAnimating
        ) {
            return
        }

        if (engine.keepPlaying()) {
            publishState()
        }
    }

    fun finishGame() {
        if (
            !engine.hasGame() ||
            _uiState.value.isAnimating
        ) {
            return
        }

        if (engine.finishGame()) {
            publishState()
        }
    }

    fun completeAnimation(
        animation: MoveAnimation
    ) {
        val state = _uiState.value

        if (state.animation !== animation) {
            return
        }

        _uiState.value = state.copy(
            animation = null
        )
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(
            errorMessage = null
        )
    }

    fun restoreGame(
        board: PlayableBoard,
        state: GameState,
        previousState: GameState? = null
    ) {
        require(
            board.gridType == state.board.gridType &&
                    board.definition.cells == state.board.cells
        ) {
            "Game state does not match the board definition"
        }

        engine.restoreGame(
            state,
            previousState
        )

        publishState(board = board)
    }

    private fun publishState(
        board: PlayableBoard? = _uiState.value.board,
        animation: MoveAnimation? = null
    ) {
        val gameState = engine.getState()

        val bestScore = if (board != null) {
            val key = BoardRecordKey.from(board)

            val previousBest =
                bestScores[key] ?: 0L

            val updatedBest = maxOf(
                previousBest,
                gameState.score
            )

            bestScores[key] = updatedBest

            updatedBest
        } else {
            0L
        }

        _uiState.value = GameUiState(
            board = board,
            gameState = gameState,
            canUndo = engine.canUndo(),
            bestScore = bestScore,
            animation = animation
        )
    }
}