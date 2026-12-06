package com.example.game2048.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.core.CellPosition
import com.example.game2048.core.Direction
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.core.TileSpawner
import com.example.game2048.data.game.GameSaveCoordinator
import com.example.game2048.data.game.RoomLocalRecordRepository
import com.example.game2048.data.game.RoomSavedGameRepository
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.domain.board.BoardRecordKey
import com.example.game2048.domain.board.BoardSnapshot
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.domain.game.SavedGame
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
import java.util.Random

@RunWith(AndroidJUnit4::class)
class GameBestScoreTest {

    private val board =
        StandardBoard.SQUARE_4

    private val key =
        BoardRecordKey.from(board)

    @Test
    fun shouldLoadExistingBestScore() =
        withGame { viewModel, _, repository ->

            repository.recordBest(
                key,
                512L,
                1000L
            )

            viewModel.startNewGame(board)

            awaitBestScore(
                viewModel,
                512L
            )

            assertEquals(
                0L,
                viewModel.uiState.value.score
            )
        }

    @Test
    fun shouldPersistNewBestScore() =
        withGame { viewModel, coordinator, repository ->

            prepareGame(viewModel)

            moveAndComplete(viewModel)

            assertEquals(
                4L,
                viewModel.uiState.value.bestScore
            )

            coordinator.awaitIdle()

            assertEquals(
                4L,
                repository.getBestScore(key)
            )
        }

    @Test
    fun shouldNotDecreaseBestScoreAfterUndo() =
        withGame { viewModel, coordinator, repository ->

            prepareGame(viewModel)

            moveAndComplete(viewModel)

            viewModel.undo()

            coordinator.awaitIdle()

            assertEquals(
                0L,
                viewModel.uiState.value.score
            )

            assertEquals(
                4L,
                viewModel.uiState.value.bestScore
            )

            assertEquals(
                4L,
                repository.getBestScore(key)
            )
        }

    @Test
    fun shouldPreserveBestScoreAfterRestart() =
        withGame { viewModel, coordinator, repository ->

            prepareGame(viewModel)

            moveAndComplete(viewModel)

            viewModel.restartGame()

            coordinator.awaitIdle()

            assertEquals(
                0L,
                viewModel.uiState.value.score
            )

            assertEquals(
                4L,
                viewModel.uiState.value.bestScore
            )

            assertEquals(
                4L,
                repository.getBestScore(key)
            )
        }

    @Test
    fun shouldLoadSeparateRecordWhenBoardChanges() =
        withGame { viewModel, _, repository ->

            val anotherBoard =
                StandardBoard.HEX_19

            repository.recordBest(
                key,
                512L,
                1000L
            )

            repository.recordBest(
                BoardRecordKey.from(anotherBoard),
                128L,
                2000L
            )

            viewModel.startNewGame(board)

            awaitBestScore(
                viewModel,
                512L
            )

            viewModel.startNewGame(anotherBoard)

            awaitBestScore(
                viewModel,
                128L
            )

            viewModel.startNewGame(board)

            awaitBestScore(
                viewModel,
                512L
            )
        }

    @Test
    fun shouldPreserveRecordAfterFinishingGame() =
        withGame { viewModel, coordinator, repository ->

            val state = GameState(
                board.definition,
                mapOf(
                    CellPosition(0, 0) to 1024L,
                    CellPosition(1, 0) to 1024L
                ),
                0L,
                false,
                GameStatus.ACTIVE
            )

            viewModel.restoreGame(
                board,
                state
            )

            moveAndComplete(viewModel)

            assertEquals(
                GameStatus.VICTORY,
                viewModel.uiState.value.status
            )

            viewModel.finishGame()

            coordinator.awaitIdle()

            assertEquals(
                GameStatus.FINISHED,
                viewModel.uiState.value.status
            )

            assertNull(
                coordinator.load()
            )

            assertEquals(
                2048L,
                repository.getBestScore(key)
            )
        }

    @Test
    fun shouldRecordScoreOfPreviouslySavedGame() =
        withGame { viewModel, coordinator, repository ->

            val state = GameState(
                board.definition,
                mapOf(
                    CellPosition(0, 0) to 64L,
                    CellPosition(3, 3) to 2L
                ),
                256L,
                false,
                GameStatus.ACTIVE
            )

            viewModel.restoreGame(
                board,
                state
            )

            coordinator.awaitIdle()

            assertEquals(
                256L,
                repository.getBestScore(key)
            )
        }

    @Test
    fun shouldRestoreBestScoreAboveCurrentScore() =
        withGame(
            restoreOnStartup = true,
            initialBestScore = 512L,
            initialGame = createSavedGame()
        ) { viewModel, coordinator, repository ->

            withTimeout(5000L) {
                viewModel.startupState.first {
                    it != GameStartupState.Loading
                }
            }

            assertEquals(
                GameStartupState.Ready,
                viewModel.startupState.value
            )

            awaitBestScore(
                viewModel,
                512L
            )

            assertEquals(
                128L,
                viewModel.uiState.value.score
            )

            coordinator.awaitIdle()

            assertEquals(
                512L,
                repository.getBestScore(key)
            )
        }

    private fun prepareGame(
        viewModel: GameViewModel
    ) {

        val state = GameState(
            board.definition,
            mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            ),
            0L,
            false,
            GameStatus.ACTIVE
        )

        viewModel.restoreGame(
            board,
            state
        )
    }

    private fun moveAndComplete(
        viewModel: GameViewModel
    ) {

        viewModel.move(Direction.LEFT)

        viewModel.uiState.value.animation?.let {
            viewModel.completeAnimation(it)
        }
    }

    private suspend fun awaitBestScore(
        viewModel: GameViewModel,
        expected: Long
    ) {

        withTimeout(5000L) {
            viewModel.uiState.first {
                it.bestScore == expected
            }
        }

        assertEquals(
            expected,
            viewModel.uiState.value.bestScore
        )
    }

    private fun createSavedGame(): SavedGame {

        val snapshot =
            BoardSnapshot.from(board)

        val state = GameState(
            snapshot.definition,
            mapOf(
                CellPosition(0, 0) to 32L,
                CellPosition(3, 3) to 2L
            ),
            128L,
            false,
            GameStatus.ACTIVE
        )

        return SavedGame(
            board = snapshot,
            currentState = state
        )
    }

    private fun withGame(
        restoreOnStartup: Boolean = false,
        initialBestScore: Long = 0L,
        initialGame: SavedGame? = null,
        block: suspend (
            GameViewModel,
            GameSaveCoordinator,
            RoomLocalRecordRepository
        ) -> Unit
    ): Unit = runBlocking {

        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        val database = Room.inMemoryDatabaseBuilder(
            context,
            GameDatabase::class.java
        ).build()

        val job = SupervisorJob()

        val scope = CoroutineScope(
            job + Dispatchers.Default
        )

        val recordRepository =
            RoomLocalRecordRepository(
                database.localRecordDao()
            )

        val savedGameRepository =
            RoomSavedGameRepository(
                database.savedGameDao()
            )

        val coordinator = GameSaveCoordinator(
            repository = savedGameRepository,
            scope = scope,
            recordRepository = recordRepository
        )

        val store = ViewModelStore()

        try {
            withTimeout(15000L) {

                if (initialBestScore > 0L) {

                    recordRepository.recordBest(
                        key,
                        initialBestScore,
                        1000L
                    )
                }

                if (initialGame != null) {
                    savedGameRepository.save(
                        initialGame
                    )
                }

                withContext(Dispatchers.Main) {

                    val factory =
                        object : ViewModelProvider.Factory {

                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(
                                modelClass: Class<T>
                            ): T {

                                return GameViewModel(
                                    engine = GameEngine(
                                        TileSpawner(
                                            Random(42L)
                                        )
                                    ),
                                    saveCoordinator = coordinator,
                                    restoreOnStartup = restoreOnStartup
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
                        recordRepository
                    )
                }
            }

        } finally {

            try {
                withContext(Dispatchers.Main) {
                    store.clear()
                }

            } finally {

                try {
                    job.cancelAndJoin()

                } finally {
                    database.close()
                }
            }
        }
    }
}