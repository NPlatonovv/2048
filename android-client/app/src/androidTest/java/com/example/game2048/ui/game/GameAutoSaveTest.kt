package com.example.game2048.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.core.CellPosition
import com.example.game2048.core.Direction
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.core.TileSpawner
import com.example.game2048.data.game.GameSaveCoordinator
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.domain.game.SavedGame
import com.example.game2048.domain.game.SavedGameRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Random

@RunWith(AndroidJUnit4::class)
class GameAutoSaveTest {

    @Test
    fun shouldSaveNewGameAutomatically() =
        withGame { viewModel, coordinator, repository ->

            viewModel.startNewGame(
                StandardBoard.SQUARE_4
            )

            coordinator.awaitIdle()

            val saved = requireNotNull(
                repository.load()
            )

            assertEquals(
                StandardBoard.SQUARE_4.id,
                saved.board.id
            )

            assertEquals(
                2,
                saved.currentState.occupiedCellCount
            )

            assertEquals(
                0L,
                saved.currentState.score
            )

            assertNull(saved.previousState)
        }

    @Test
    fun shouldSaveSuccessfulMoveAndUndoState() =
        withGame { viewModel, coordinator, repository ->

            prepareGame(viewModel)

            val before = requireNotNull(
                viewModel.uiState.value.gameState
            )

            moveAndComplete(
                viewModel,
                Direction.LEFT
            )

            coordinator.awaitIdle()

            val saved = requireNotNull(
                repository.load()
            )

            assertEquals(
                4L,
                saved.currentState.score
            )

            assertEquals(
                before.tiles,
                saved.previousState?.tiles
            )

            assertEquals(
                before.score,
                saved.previousState?.score
            )
        }

    @Test
    fun shouldNotSaveUnsuccessfulMove() =
        withGame { viewModel, coordinator, repository ->

            prepareGame(
                viewModel = viewModel,
                tiles = mapOf(
                    CellPosition(0, 0) to 2L,
                    CellPosition(0, 1) to 4L
                )
            )

            viewModel.move(Direction.LEFT)

            coordinator.awaitIdle()

            assertEquals(
                0,
                repository.saveCount
            )
        }

    @Test
    fun shouldSaveRestoredStateAfterUndo() =
        withGame { viewModel, coordinator, repository ->

            prepareGame(viewModel)

            val original = requireNotNull(
                viewModel.uiState.value.gameState
            )

            moveAndComplete(
                viewModel,
                Direction.LEFT
            )

            viewModel.undo()

            coordinator.awaitIdle()

            val saved = requireNotNull(
                repository.load()
            )

            assertEquals(
                original.tiles,
                saved.currentState.tiles
            )

            assertEquals(
                original.score,
                saved.currentState.score
            )

            assertNull(saved.previousState)

            assertFalse(
                viewModel.uiState.value.canUndo
            )

            assertEquals(
                2,
                repository.saveCount
            )
        }

    @Test
    fun shouldReplaceSaveAfterRestart() =
        withGame { viewModel, coordinator, repository ->

            prepareGame(viewModel)

            moveAndComplete(
                viewModel,
                Direction.LEFT
            )

            viewModel.restartGame()

            coordinator.awaitIdle()

            val saved = requireNotNull(
                repository.load()
            )

            assertEquals(
                0L,
                saved.currentState.score
            )

            assertEquals(
                2,
                saved.currentState.occupiedCellCount
            )

            assertNull(saved.previousState)
        }

    @Test
    fun shouldNotSaveOnPauseOrResume() =
        withGame { viewModel, coordinator, repository ->

            viewModel.startNewGame(
                StandardBoard.SQUARE_4
            )

            coordinator.awaitIdle()

            val originalCount =
                repository.saveCount

            viewModel.pauseGame()
            viewModel.resumeGame()

            coordinator.awaitIdle()

            assertEquals(
                originalCount,
                repository.saveCount
            )
        }

    @Test
    fun shouldSaveVictoryState() =
        withGame { viewModel, coordinator, repository ->

            prepareGame(
                viewModel = viewModel,
                tiles = mapOf(
                    CellPosition(0, 0) to 1024L,
                    CellPosition(1, 0) to 1024L
                )
            )

            moveAndComplete(
                viewModel,
                Direction.LEFT
            )

            coordinator.awaitIdle()

            val saved = requireNotNull(
                repository.load()
            )

            assertEquals(
                GameStatus.VICTORY,
                saved.currentState.status
            )

            assertTrue(
                saved.currentState.isVictoryAchieved
            )
        }

    @Test
    fun shouldSaveActiveGameAfterKeepPlaying() =
        withGame { viewModel, coordinator, repository ->

            prepareGame(
                viewModel = viewModel,
                tiles = mapOf(
                    CellPosition(0, 0) to 1024L,
                    CellPosition(1, 0) to 1024L
                )
            )

            moveAndComplete(
                viewModel,
                Direction.LEFT
            )

            viewModel.keepPlaying()

            coordinator.awaitIdle()

            val saved = requireNotNull(
                repository.load()
            )

            assertEquals(
                GameStatus.ACTIVE,
                saved.currentState.status
            )

            assertTrue(
                saved.currentState.isVictoryAchieved
            )
        }

    @Test
    fun shouldClearSaveAfterFinishGame() =
        withGame { viewModel, coordinator, repository ->

            prepareGame(
                viewModel = viewModel,
                tiles = mapOf(
                    CellPosition(0, 0) to 1024L,
                    CellPosition(1, 0) to 1024L
                )
            )

            moveAndComplete(
                viewModel,
                Direction.LEFT
            )

            viewModel.finishGame()

            coordinator.awaitIdle()

            assertNull(
                repository.load()
            )

            assertEquals(
                1,
                repository.clearCount
            )

            assertEquals(
                GameStatus.FINISHED,
                viewModel.uiState.value.status
            )
        }

    @Test
    fun shouldClearSaveAfterGameOver() =
        withGame { viewModel, coordinator, repository ->

            val board = StandardBoard.SQUARE_3

            val tiles = mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L,
                CellPosition(2, 0) to 8L,

                CellPosition(0, 1) to 16L,
                CellPosition(1, 1) to 32L,
                CellPosition(2, 1) to 64L,

                CellPosition(0, 2) to 128L,
                CellPosition(1, 2) to 256L,
                CellPosition(2, 2) to 512L
            )

            val state = GameState(
                board.definition,
                tiles,
                0L,
                false,
                GameStatus.ACTIVE
            )

            viewModel.restoreGame(
                board,
                state
            )

            moveAndComplete(
                viewModel,
                Direction.LEFT
            )

            coordinator.awaitIdle()

            assertEquals(
                GameStatus.GAME_OVER,
                viewModel.uiState.value.status
            )

            assertNull(repository.load())

            assertEquals(
                1,
                repository.clearCount
            )
        }

    @Test
    fun shouldNotPersistDuringRestore() =
        withGame { viewModel, coordinator, repository ->

            prepareGame(viewModel)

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
    fun shouldNotSaveWhenAnimationCompletes() =
        withGame { viewModel, coordinator, repository ->

            prepareGame(viewModel)

            viewModel.move(Direction.LEFT)

            coordinator.awaitIdle()

            assertEquals(
                1,
                repository.saveCount
            )

            val animation = requireNotNull(
                viewModel.uiState.value.animation
            )

            viewModel.completeAnimation(animation)

            coordinator.awaitIdle()

            assertEquals(
                1,
                repository.saveCount
            )
        }

    private fun prepareGame(
        viewModel: GameViewModel,
        tiles: Map<CellPosition, Long> = mapOf(
            CellPosition(0, 0) to 2L,
            CellPosition(1, 0) to 2L
        )
    ) {
        val board = StandardBoard.SQUARE_4

        val state = GameState(
            board.definition,
            tiles,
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
        viewModel: GameViewModel,
        direction: Direction
    ) {
        viewModel.move(direction)

        viewModel.uiState.value.animation?.let {
            viewModel.completeAnimation(it)
        }
    }

    private fun withGame(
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

        val repository = TestRepository()

        val coordinator =
            GameSaveCoordinator(
                repository = repository,
                scope = scope
            )

        val store = ViewModelStore()

        try {
            withTimeout(10000L) {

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
                                    saveCoordinator =
                                        coordinator
                                ) as T
                            }
                        }

                    val viewModel =
                        ViewModelProvider(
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

    private class TestRepository :
        SavedGameRepository {

        private var savedGame: SavedGame? = null

        var saveCount = 0
            private set

        var clearCount = 0
            private set

        override suspend fun load(): SavedGame? {
            return savedGame
        }

        override suspend fun save(
            game: SavedGame
        ) {
            savedGame = game
            saveCount++
        }

        override suspend fun clear() {
            savedGame = null
            clearCount++
        }
    }
}