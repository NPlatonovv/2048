package com.example.game2048.ui.game

import androidx.lifecycle.ViewModel
import com.example.game2048.core.Direction
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameState
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.ui.game.animation.MoveAnimation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GameViewModel(
    private val engine: GameEngine = GameEngine()
) : ViewModel() {

    private val bestScores = mutableMapOf<String, Long>()

    private val _uiState = MutableStateFlow(
        GameUiState()
    )

    val uiState: StateFlow<GameUiState> =
        _uiState.asStateFlow()

    fun startNewGame(board: StandardBoard) {
        engine.startNewGame(board.definition)

        publishState(board)
    }

    fun restartGame() {
        val board = _uiState.value.board ?: return

        startNewGame(board)
    }

    fun move(direction: Direction) {
        if (!_uiState.value.canMove) {
            return
        }

        val gridType = engine.getState().board.gridType

        if (!gridType.supports(direction)) {
            return
        }

        try {
            if (engine.move(direction)) {

                val animation = engine.lastMoveResult?.let {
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
            _uiState.value = _uiState.value.copy(
                errorMessage = "Game value limit reached."
            )
        }
    }

    fun completeAnimation(animation: MoveAnimation) {
        val state = _uiState.value

        if (state.animation !== animation) {
            return
        }

        _uiState.value = state.copy(
            animation = null
        )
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
        if (!_uiState.value.isPaused) {
            return
        }

        _uiState.value = _uiState.value.copy(
            isPaused = false
        )
    }

    fun keepPlaying() {
        if (_uiState.value.isAnimating) {
            return
        }

        if (engine.hasGame() && engine.keepPlaying()) {
            publishState()
        }
    }

    fun finishGame() {
        if (_uiState.value.isAnimating) {
            return
        }

        if (engine.hasGame() && engine.finishGame()) {
            publishState()
        }
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(
            errorMessage = null
        )
    }

    fun restoreGame(
        board: StandardBoard,
        state: GameState,
        previousState: GameState? = null
    ) {
        require(
            board.definition.gridType ==
                    state.board.gridType &&
                    board.definition.cells ==
                    state.board.cells
        ) {
            "Board metadata does not match game state"
        }

        engine.restoreGame(state, previousState)

        publishState(board)
    }

    private fun publishState(
        board: StandardBoard? = _uiState.value.board,
        animation: MoveAnimation? = null
    ) {
        val state = engine.getState()

        val bestScore = if (board != null) {
            val previousBest = bestScores[board.id] ?: 0L

            val newBest = maxOf(
                previousBest,
                state.score
            )

            bestScores[board.id] = newBest

            newBest
        } else {
            state.score
        }

        _uiState.value = GameUiState(
            board = board,
            gameState = state,
            canUndo = engine.canUndo(),
            bestScore = bestScore,
            animation = animation
        )
    }
}