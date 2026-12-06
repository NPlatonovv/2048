package com.example.game2048.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.core.GridType
import com.example.game2048.data.game.GameSaveCoordinator
import com.example.game2048.domain.board.BoardSnapshot
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.domain.game.SavedGame
import com.example.game2048.domain.game.SavedGameRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameRestorationTest {

    @Test
    fun shouldBecomeReadyWithoutSavedGame() =
        withGame { viewModel, _, _ ->

            awaitStartup(viewModel)

            assertEquals(
                GameStartupState.Ready,
                viewModel.startupState.value
            )

            assertFalse(
                viewModel.uiState.value.canContinue
            )

            assertNull(
                viewModel.uiState.value.gameState
            )
        }

    @Test
    fun shouldRestoreSavedGame() =
        withGame(
            repository = TestRepository(
                savedGame = createSavedGame()
            )
        ) { viewModel, _, repository ->

            awaitStartup(viewModel)

            val saved = requireNotNull(
                repository.savedGame
            )

            val restored = requireNotNull(
                viewModel.uiState.value.gameState
            )

            assertEquals(
                GameStartupState.Ready,
                viewModel.startupState.value
            )

            assertEquals(
                saved.board.id,
                viewModel.uiState.value.board?.id
            )

            assertEquals(
                saved.currentState.tiles,
                restored.tiles
            )

            assertEquals(
                saved.currentState.score,
                restored.score
            )

            assertEquals(
                saved.currentState.status,
                restored.status
            )

            assertTrue(
                viewModel.uiState.value.canContinue
            )
        }

    @Test
    fun shouldRestoreUndoAvailability() =
        withGame(
            repository = TestRepository(
                savedGame = createSavedGame()
            )
        ) { viewModel, _, _ ->

            awaitStartup(viewModel)

            assertTrue(
                viewModel.uiState.value.canUndo
            )
        }

    @Test
    fun shouldAllowUndoAfterRestoration() =
        withGame(
            repository = TestRepository(
                savedGame = createSavedGame()
            )
        ) { viewModel, coordinator, repository ->

            val previous = requireNotNull(
                repository.savedGame?.previousState
            )

            awaitStartup(viewModel)

            viewModel.undo()

            coordinator.awaitIdle()

            val restored = requireNotNull(
                viewModel.uiState.value.gameState
            )

            assertEquals(
                previous.tiles,
                restored.tiles
            )

            assertEquals(
                previous.score,
                restored.score
            )

            assertFalse(
                viewModel.uiState.value.canUndo
            )

            assertNull(
                repository.savedGame?.previousState
            )
        }

    @Test
    fun shouldRestoreGameWithoutUndo() =
        withGame(
            repository = TestRepository(
                savedGame = createSavedGame().copy(
                    previousState = null
                )
            )
        ) { viewModel, _, _ ->

            awaitStartup(viewModel)

            assertTrue(
                viewModel.uiState.value.canContinue
            )

            assertFalse(
                viewModel.uiState.value.canUndo
            )
        }

    @Test
    fun shouldRestoreVictoryGame() =
        withGame(
            repository = TestRepository(
                savedGame = createVictoryGame()
            )
        ) { viewModel, _, _ ->

            awaitStartup(viewModel)

            assertEquals(
                GameStatus.VICTORY,
                viewModel.uiState.value.status
            )

            assertTrue(
                viewModel.uiState.value.canContinue
            )

            assertTrue(
                viewModel.uiState.value.gameState!!
                    .isVictoryAchieved
            )

            assertFalse(
                viewModel.uiState.value.canMove
            )
        }

    @Test
    fun shouldContinueRestoredVictoryGame() =
        withGame(
            repository = TestRepository(
                savedGame = createVictoryGame()
            )
        ) { viewModel, coordinator, repository ->

            awaitStartup(viewModel)

            viewModel.keepPlaying()

            coordinator.awaitIdle()

            assertEquals(
                GameStatus.ACTIVE,
                viewModel.uiState.value.status
            )

            assertTrue(
                repository.savedGame!!
                    .currentState.isVictoryAchieved
            )

            assertEquals(
                GameStatus.ACTIVE,
                repository.savedGame!!
                    .currentState.status
            )
        }

    @Test
    fun shouldNotSaveAgainDuringRestoration() =
        withGame(
            repository = TestRepository(
                savedGame = createSavedGame()
            )
        ) { viewModel, coordinator, repository ->

            awaitStartup(viewModel)

            coordinator.awaitIdle()

            assertEquals(
                0,
                repository.saveCount
            )

            assertEquals(
                0,
                repository.clearCount
            )
        }

    @Test
    fun shouldNotRestoreTemporaryUiState() =
        withGame(
            repository = TestRepository(
                savedGame = createSavedGame()
            )
        ) { viewModel, _, _ ->

            awaitStartup(viewModel)

            val state = viewModel.uiState.value

            assertFalse(state.isPaused)
            assertFalse(state.isAnimating)
            assertNull(state.animation)
            assertNull(state.errorMessage)
        }

    @Test
    fun shouldRestoreCustomBoardSnapshot() =
        withGame(
            repository = TestRepository(
                savedGame = createCustomBoardGame()
            )
        ) { viewModel, _, repository ->

            awaitStartup(viewModel)

            val expected = requireNotNull(
                repository.savedGame
            ).board

            val actual = requireNotNull(
                viewModel.uiState.value.board
            )

            assertEquals(
                expected.id,
                actual.id
            )

            assertEquals(
                expected.title,
                actual.title
            )

            assertEquals(
                expected.gridType,
                actual.gridType
            )

            assertEquals(
                expected.definition.cells,
                actual.definition.cells
            )

            assertFalse(
                actual.definition.contains(
                    CellPosition(0, 0)
                )
            )
        }

    @Test
    fun shouldBlockNewGameDuringLoading() =
        withGame(
            repository = TestRepository(
                savedGame = createSavedGame(),
                loadGate = CompletableDeferred()
            )
        ) { viewModel, coordinator, repository ->

            assertEquals(
                GameStartupState.Loading,
                viewModel.startupState.value
            )

            viewModel.startNewGame(
                StandardBoard.HEX_19
            )

            coordinator.awaitIdle()

            assertEquals(
                0,
                repository.saveCount
            )

            assertNull(
                viewModel.uiState.value.gameState
            )

            repository.loadGate!!.complete(Unit)

            awaitStartup(viewModel)

            assertEquals(
                StandardBoard.SQUARE_4.id,
                viewModel.uiState.value.board?.id
            )
        }

    @Test
    fun shouldReportRestorationFailure() =
        withGame(
            repository = TestRepository(
                savedGame = createSavedGame(),
                failLoad = true
            )
        ) { viewModel, _, repository ->

            awaitStartup(viewModel)

            assertTrue(
                viewModel.startupState.value
                        is GameStartupState.Error
            )

            assertNotNull(
                repository.savedGame
            )

            assertEquals(
                0,
                repository.clearCount
            )

            assertFalse(
                viewModel.uiState.value.canContinue
            )
        }

    @Test
    fun shouldRestoreGameAfterRetry() =
        withGame(
            repository = TestRepository(
                savedGame = createSavedGame(),
                failLoad = true
            )
        ) { viewModel, _, repository ->

            awaitStartup(viewModel)

            assertTrue(
                viewModel.startupState.value
                        is GameStartupState.Error
            )

            repository.failLoad = false

            viewModel.retryStartup()

            awaitStartup(viewModel)

            assertEquals(
                GameStartupState.Ready,
                viewModel.startupState.value
            )

            assertTrue(
                viewModel.uiState.value.canContinue
            )
        }

    @Test
    fun shouldDiscardSavedGameAfterFailure() =
        withGame(
            repository = TestRepository(
                savedGame = createSavedGame(),
                failLoad = true
            )
        ) { viewModel, _, repository ->

            awaitStartup(viewModel)

            viewModel.discardSavedGame()

            awaitStartup(viewModel)

            assertEquals(
                GameStartupState.Ready,
                viewModel.startupState.value
            )

            assertNull(
                repository.savedGame
            )

            assertEquals(
                1,
                repository.clearCount
            )

            assertFalse(
                viewModel.uiState.value.canContinue
            )
        }

    @Test
    fun shouldReportDiscardFailure() =
        withGame(
            repository = TestRepository(
                savedGame = createSavedGame(),
                failLoad = true,
                failClear = true
            )
        ) { viewModel, _, repository ->

            awaitStartup(viewModel)

            viewModel.discardSavedGame()

            awaitStartup(viewModel)

            assertTrue(
                viewModel.startupState.value
                        is GameStartupState.Error
            )

            assertNotNull(
                repository.savedGame
            )
        }

    @Test
    fun shouldAllowNewGameAfterRestoration() =
        withGame(
            repository = TestRepository(
                savedGame = createSavedGame()
            )
        ) { viewModel, coordinator, repository ->

            awaitStartup(viewModel)

            viewModel.startNewGame(
                StandardBoard.HEX_19
            )

            coordinator.awaitIdle()

            assertEquals(
                StandardBoard.HEX_19.id,
                repository.savedGame?.board?.id
            )

            assertEquals(
                0L,
                repository.savedGame?.currentState?.score
            )

            assertNull(
                repository.savedGame?.previousState
            )
        }

    private suspend fun awaitStartup(
        viewModel: GameViewModel
    ) {
        withTimeout(5000L) {
            viewModel.startupState.first {
                it != GameStartupState.Loading
            }
        }
    }

    private fun withGame(
        repository: TestRepository = TestRepository(),
        block: suspend (
            GameViewModel,
            GameSaveCoordinator,
            TestRepository
        ) -> Unit
    ): Unit = runBlocking {

        val job = SupervisorJob()

        val scope = CoroutineScope(
            job + Dispatchers.Default
        )

        val coordinator = GameSaveCoordinator(
            repository = repository,
            scope = scope
        )

        val store = ViewModelStore()

        try {
            withTimeout(15000L) {
                withContext(Dispatchers.Main) {

                    val factory =
                        object : ViewModelProvider.Factory {

                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(
                                modelClass: Class<T>
                            ): T {
                                return GameViewModel(
                                    engine = GameEngine(),
                                    saveCoordinator = coordinator,
                                    restoreOnStartup = true
                                ) as T
                            }
                        }

                    val viewModel = ViewModelProvider(
                        store,
                        factory
                    )[GameViewModel::class.java]

                    block(
                        viewModel,
                        coordinator,
                        repository
                    )
                }
            }
        } finally {
            withContext(Dispatchers.Main) {
                store.clear()
            }

            job.cancelAndJoin()
        }
    }

    private fun createSavedGame(): SavedGame {
        val board = BoardSnapshot.from(
            StandardBoard.SQUARE_4
        )

        val previous = GameState(
            board.definition,
            mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            ),
            0L,
            false,
            GameStatus.ACTIVE
        )

        val current = GameState(
            board.definition,
            mapOf(
                CellPosition(0, 0) to 4L,
                CellPosition(3, 3) to 2L
            ),
            4L,
            false,
            GameStatus.ACTIVE
        )

        return SavedGame(
            board = board,
            currentState = current,
            previousState = previous
        )
    }

    private fun createVictoryGame(): SavedGame {
        val board = BoardSnapshot.from(
            StandardBoard.SQUARE_4
        )

        val state = GameState(
            board.definition,
            mapOf(
                CellPosition(0, 0) to 2048L,
                CellPosition(3, 3) to 2L
            ),
            2048L,
            true,
            GameStatus.VICTORY
        )

        return SavedGame(
            board = board,
            currentState = state
        )
    }

    private fun createCustomBoardGame(): SavedGame {
        val customBoard = CustomBoard.createDraft(
            name = "Hexagonal Ring",
            gridType = GridType.HEXAGONAL,
            cells = BoardFactory.hexagonal(2).cells -
                    CellPosition(0, 0)
        )

        val board = BoardSnapshot.from(
            customBoard
        )

        val state = GameState(
            board.definition,
            mapOf(
                CellPosition(-2, 0) to 8L,
                CellPosition(2, 0) to 4L
            ),
            16L,
            false,
            GameStatus.ACTIVE
        )

        return SavedGame(
            board = board,
            currentState = state
        )
    }

    private class TestRepository(
        @Volatile
        var savedGame: SavedGame? = null,

        @Volatile
        var failLoad: Boolean = false,

        @Volatile
        var failClear: Boolean = false,

        val loadGate: CompletableDeferred<Unit>? = null
    ) : SavedGameRepository {

        var saveCount = 0
            private set

        var clearCount = 0
            private set

        override suspend fun load(): SavedGame? {
            loadGate?.await()

            if (failLoad) {
                throw IllegalStateException(
                    "Simulated load failure"
                )
            }

            return savedGame
        }

        override suspend fun save(
            game: SavedGame
        ) {
            savedGame = game
            saveCount++
        }

        override suspend fun clear() {
            if (failClear) {
                throw IllegalStateException(
                    "Simulated clear failure"
                )
            }

            savedGame = null
            clearCount++
        }
    }
}