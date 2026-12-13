package com.example.game2048.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game2048.core.Direction
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.core.ReplayTrace
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect

class GameViewModel(
    private var engine: GameEngine = GameEngine(),
    private val saveCoordinator: GameSaveCoordinator? = null,
    restoreOnStartup: Boolean = false,
    private val recordReplays: Boolean = false
) : ViewModel() {

    private var replayTrace: ReplayTrace? = null

    private val bestScores =
        mutableMapOf<BoardRecordKey, Long>()

    private val queuedBestScores = mutableMapOf<BoardRecordKey, Long>()

    private var observedRecordKey: BoardRecordKey? = null

    private var recordObservationJob: Job? = null

    private val _uiState =
        MutableStateFlow(GameUiState())

    val uiState = _uiState.asStateFlow()

    private val _startupState = MutableStateFlow<GameStartupState>(
        if (restoreOnStartup) {
            GameStartupState.Loading
        } else {
            GameStartupState.Ready
        }
    )

    val startupState = _startupState.asStateFlow()

    init {
        if (saveCoordinator != null) {
            viewModelScope.launch {
                saveCoordinator.lastError.collect { error ->
                    if (error != null && _startupState.value == GameStartupState.Ready) {
                        _uiState.update { it.copy(errorMessage = "Unable to save game progress.") }
                    }
                }
            }
            viewModelScope.launch {

                saveCoordinator.lastRecordError.collect { error ->

                    if (error != null) queuedBestScores.clear()
                    if (
                        error != null &&
                        _startupState.value == GameStartupState.Ready
                    ) {
                        _uiState.update {
                            it.copy(
                                errorMessage =
                                    "Unable to save the local best score."
                            )
                        }
                    }
                }
            }
        }

        if (restoreOnStartup) {
            requireNotNull(saveCoordinator) {
                "Save coordinator is required for startup restoration"
            }

            loadSavedGame()
        }
    }

    fun startNewGame(
        board: PlayableBoard
    ) {
        if (_startupState.value != GameStartupState.Ready) {
            return
        }

        replayTrace = if (recordReplays) ReplayTrace.start(SecureRandom().nextLong()) else null
        if (recordReplays) engine = ReplayTrace.newEngine(requireNotNull(replayTrace).seed())
        engine.startNewGame(board.definition)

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

            appendReplay(ReplayTrace.moveCode(direction))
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
        appendReplay(ReplayTrace.UNDO)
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
            appendReplay(ReplayTrace.KEEP_PLAYING)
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
            appendReplay(ReplayTrace.FINISH)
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

    private fun appendReplay(action: Char) {
        replayTrace = replayTrace?.takeIf { it.actions().length < ReplayTrace.MAX_ACTIONS }?.append(action)
    }

    fun restoreGame(
        board: PlayableBoard,
        state: GameState,
        previousState: GameState? = null
    ) {
        restoreGameInternal(board, state, previousState, null, null)
    }

    private fun restoreGameInternal(
        board: PlayableBoard,
        state: GameState,
        previousState: GameState?,
        replay: ReplayTrace?,
        reconstructed: GameEngine?
    ) {
        require(
            board.gridType == state.board.gridType &&
                    board.definition.cells ==
                    state.board.cells
        ) {
            "Game state does not match the board"
        }

        if (reconstructed != null) engine = reconstructed else engine.restoreGame(state, previousState)
        replayTrace = replay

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
            animation = animation,
            replay = replayTrace
        )

        observeBestScore(recordKey)

        persistBestScore(
            key = recordKey,
            score = bestScore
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
                            engine.getPreviousState(),
                        replay = replayTrace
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

    private fun loadSavedGame() {
        val coordinator = requireNotNull(saveCoordinator)

        _startupState.value = GameStartupState.Loading

        viewModelScope.launch {
            try {
                val savedGame = coordinator.load()

                if (savedGame != null) {
                    val replay = savedGame.replay
                    val restoredEngine = if (recordReplays && replay != null) withContext(Dispatchers.Default) {
                        runCatching {
                            replay.reconstruct(savedGame.board.definition).also {
                                require(ReplayTrace.sameState(it.state, savedGame.currentState))
                                require(ReplayTrace.sameState(it.previousState, savedGame.previousState))
                            }
                        }.getOrNull()
                    } else null
                    restoreGameInternal(savedGame.board, savedGame.currentState, savedGame.previousState,
                        replay.takeIf { restoredEngine != null }, restoredEngine)
                }

                _startupState.value = GameStartupState.Ready

            } catch (exception: CancellationException) {
                throw exception

            } catch (_: Exception) {
                _startupState.value = GameStartupState.Error(
                    message = "Unable to restore the saved game."
                )
            }
        }
    }

    fun retryStartup() {
        if (_startupState.value !is GameStartupState.Error) {
            return
        }

        loadSavedGame()
    }

    fun discardSavedGame() {
        if (_startupState.value !is GameStartupState.Error) {
            return
        }

        val coordinator = requireNotNull(saveCoordinator)

        _startupState.value = GameStartupState.Loading

        viewModelScope.launch {
            try {
                coordinator.clearAndAwait()

                _uiState.value = GameUiState()

                _startupState.value = GameStartupState.Ready

            } catch (exception: CancellationException) {
                throw exception

            } catch (_: Exception) {
                _startupState.value = GameStartupState.Error(
                    message = "Unable to delete the saved game."
                )
            }
        }
    }

    private fun observeBestScore(
        key: BoardRecordKey
    ) {
        val coordinator = saveCoordinator ?: return

        if (
            observedRecordKey == key &&
            recordObservationJob?.isActive == true
        ) {
            return
        }

        recordObservationJob?.cancel()

        observedRecordKey = key

        recordObservationJob = viewModelScope.launch {

            coordinator.observeBestScore(key)
                .catch { exception ->

                    if (exception is CancellationException) {
                        throw exception
                    }

                    if (observedRecordKey == key) {
                        _uiState.update {
                            it.copy(
                                errorMessage =
                                    "Unable to load the local best score."
                            )
                        }
                    }
                }
                .collect { storedBestScore ->

                    if (observedRecordKey != key) {
                        return@collect
                    }

                    val bestScore = maxOf(
                        bestScores[key] ?: 0L,
                        storedBestScore
                    )

                    bestScores[key] = bestScore

                    _uiState.update { current ->

                        val currentKey = current.board?.let {
                            BoardRecordKey.from(it)
                        }

                        if (currentKey == key) {
                            current.copy(
                                bestScore = maxOf(
                                    current.bestScore,
                                    bestScore
                                )
                            )
                        } else {
                            current
                        }
                    }
                }
        }
    }

    private fun persistBestScore(
        key: BoardRecordKey,
        score: Long
    ) {
        val coordinator = saveCoordinator ?: return

        if (score <= (queuedBestScores[key] ?: 0L)) return
        try {
            coordinator.recordBest(
                key = key,
                score = score
            )
            queuedBestScores[key] = score

        } catch (exception: CancellationException) {
            throw exception

        } catch (_: Exception) {
            _uiState.update {
                it.copy(
                    errorMessage =
                        "Unable to save the local best score."
                )
            }
        }
    }
}