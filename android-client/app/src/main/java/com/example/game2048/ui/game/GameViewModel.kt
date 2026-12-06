package com.example.game2048.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game2048.core.Direction
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.data.game.GameSaveCoordinator
import com.example.game2048.domain.board.BoardRecordKey
import com.example.game2048.domain.board.BoardSnapshot
import com.example.game2048.domain.board.PlayableBoard
import com.example.game2048.domain.game.SavedGame
import com.example.game2048.ui.game.animation.MoveAnimation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel(
    private val engine: GameEngine = GameEngine(),
    private val saveCoordinator: GameSaveCoordinator? = null
) : ViewModel() {

    private val bestScores =
        mutableMapOf<BoardRecordKey, Long>()

    private val _uiState =
        MutableStateFlow(GameUiState())

    val uiState = _uiState.asStateFlow()

    init {
        if (saveCoordinator != null) {
            viewModelScope.launch {

                saveCoordinator.lastError.collect { error ->

                    if (error != null) {
                        _uiState.update {
                            it.copy(
                                errorMessage =
                                    "Unable to save game progress."
                            )
                        }
                    }
                }
            }
        }
    }

    fun startNewGame(
        board: PlayableBoard
    ) {
        engine.startNewGame(
            board.definition
        )

        publishState(board = board)
    }

    fun restartGame() {
        val board = _uiState.value.board
            ?: return

        startNewGame(board)
    }

    fun move(
        direction: Direction
    ) {
        val state = _uiState.value

        if (!state.canMove) {
            return
        }

        val board = state.board
            ?: return

        if (!board.gridType.supports(direction)) {
            return
        }

        try {
            if (!engine.move(direction)) {
                return
            }

            val result = requireNotNull(
                engine.getLastMoveResult()
            )

            val animation = MoveAnimation(
                result = result,
                state = engine.getState()
            )

            publishState(
                board = board,
                animation = animation
            )

        } catch (_: ArithmeticException) {
            _uiState.update {
                it.copy(
                    errorMessage =
                        "Game value limit reached."
                )
            }
        }
    }

    fun undo() {
        if (!_uiState.value.canMove) {
            return
        }

        if (!engine.undo()) {
            return
        }

        publishState()
    }

    fun pauseGame() {
        val state = _uiState.value

        if (!state.canMove) {
            return
        }

        _uiState.update {
            it.copy(
                isPaused = true
            )
        }
    }

    fun resumeGame() {
        if (!_uiState.value.isPaused) {
            return
        }

        _uiState.update {
            it.copy(
                isPaused = false
            )
        }
    }

    fun keepPlaying() {
        if (!engine.hasGame() ||
            _uiState.value.isAnimating
        ) {
            return
        }

        if (engine.keepPlaying()) {
            publishState()
        }
    }

    fun finishGame() {
        if (!engine.hasGame() ||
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
        if (_uiState.value.animation !== animation) {
            return
        }

        _uiState.update {
            it.copy(
                animation = null
            )
        }
    }

    fun dismissError() {
        _uiState.update {
            it.copy(
                errorMessage = null
            )
        }
    }

    fun restoreGame(
        board: PlayableBoard,
        state: GameState,
        previousState: GameState? = null
    ) {
        require(
            board.gridType == state.board.gridType &&
                    board.definition.cells ==
                    state.board.cells
        ) {
            "Game state does not match the board"
        }

        engine.restoreGame(
            state,
            previousState
        )

        publishState(
            board = board,
            persist = false
        )
    }

    private fun publishState(
        board: PlayableBoard =
            requireNotNull(_uiState.value.board),
        animation: MoveAnimation? = null,
        persist: Boolean = true
    ) {
        val state = engine.getState()

        val recordKey =
            BoardRecordKey.from(board)

        val bestScore = maxOf(
            bestScores[recordKey] ?: 0L,
            state.score
        )

        bestScores[recordKey] = bestScore

        _uiState.value = GameUiState(
            board = board,
            gameState = state,
            canUndo = engine.canUndo(),
            bestScore = bestScore,
            animation = animation
        )

        if (persist) {
            persistGame(
                board = board,
                state = state
            )
        }
    }

    private fun persistGame(
        board: PlayableBoard,
        state: GameState
    ) {
        val coordinator =
            saveCoordinator ?: return

        try {
            when (state.status) {

                GameStatus.ACTIVE,
                GameStatus.VICTORY -> {

                    val savedGame = SavedGame(
                        board = BoardSnapshot.from(board),
                        currentState = state,
                        previousState =
                            engine.getPreviousState()
                    )

                    coordinator.save(savedGame)
                }

                GameStatus.GAME_OVER,
                GameStatus.FINISHED -> {

                    coordinator.clear()
                }
            }

        } catch (exception: Exception) {
            _uiState.update {
                it.copy(
                    errorMessage =
                        "Unable to save game progress."
                )
            }
        }
    }
}