package com.example.game2048.data.game

import com.example.game2048.core.CellPosition
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.domain.board.BoardSnapshot
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.domain.game.SavedGame
import com.example.game2048.testing.FakeSavedGameRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class GameSaveCoordinatorTest {

    @Test
    fun shouldSaveGame() =
        withCoordinator { coordinator, repository ->

            coordinator.save(
                createGame(4L)
            )

            coordinator.awaitIdle()

            assertEquals(
                4L,
                repository.savedGame?.currentState?.score
            )

            assertEquals(
                1,
                repository.saveCount
            )
        }

    @Test
    fun shouldExecuteSavesInSubmissionOrder() =
        withCoordinator { coordinator, repository ->

            coordinator.save(createGame(4L))
            coordinator.save(createGame(12L))
            coordinator.save(createGame(32L))

            coordinator.awaitIdle()

            assertEquals(
                listOf(
                    "SAVE:4",
                    "SAVE:12",
                    "SAVE:32"
                ),
                repository.operations
            )

            assertEquals(
                32L,
                repository.savedGame?.currentState?.score
            )
        }

    @Test
    fun shouldClearGameAfterPendingSaves() =
        withCoordinator { coordinator, repository ->

            coordinator.save(createGame(4L))
            coordinator.save(createGame(12L))
            coordinator.clear()

            coordinator.awaitIdle()

            assertNull(repository.savedGame)

            assertEquals(
                listOf(
                    "SAVE:4",
                    "SAVE:12",
                    "CLEAR"
                ),
                repository.operations
            )
        }

    @Test
    fun shouldSaveNewGameAfterClearCommand() =
        withCoordinator { coordinator, repository ->

            coordinator.save(createGame(128L))
            coordinator.clear()
            coordinator.save(createGame(0L))

            coordinator.awaitIdle()

            assertEquals(
                0L,
                repository.savedGame?.currentState?.score
            )

            assertEquals(
                listOf(
                    "SAVE:128",
                    "CLEAR",
                    "SAVE:0"
                ),
                repository.operations
            )
        }

    @Test
    fun shouldReportSaveFailure() =
        withCoordinator { coordinator, repository ->

            repository.shouldFailNextSave = true

            coordinator.save(createGame(4L))

            coordinator.awaitIdle()

            assertNotNull(
                coordinator.lastError.value
            )

            assertNull(repository.savedGame)
        }

    @Test
    fun shouldContinueProcessingAfterSaveFailure() =
        withCoordinator { coordinator, repository ->

            repository.shouldFailNextSave = true

            coordinator.save(createGame(4L))
            coordinator.save(createGame(12L))

            coordinator.awaitIdle()

            assertEquals(
                12L,
                repository.savedGame?.currentState?.score
            )

            assertNull(
                coordinator.lastError.value
            )

            assertEquals(
                1,
                repository.saveCount
            )
        }

    @Test
    fun shouldPreserveLatestStateDuringRapidUpdates() =
        withCoordinator { coordinator, repository ->

            repeat(100) { index ->

                coordinator.save(
                    createGame(index.toLong() * 4L)
                )
            }

            coordinator.awaitIdle()

            assertEquals(
                100,
                repository.saveCount
            )

            assertEquals(
                396L,
                repository.savedGame?.currentState?.score
            )
        }

    private fun createGame(
        score: Long
    ): SavedGame {

        val board = BoardSnapshot.from(
            StandardBoard.SQUARE_4
        )

        val state = GameState(
            board.definition,
            mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            ),
            score,
            false,
            GameStatus.ACTIVE
        )

        return SavedGame(
            board = board,
            currentState = state
        )
    }

    private fun withCoordinator(
        block: suspend (
            GameSaveCoordinator,
            FakeSavedGameRepository
        ) -> Unit
    ): Unit = runBlocking {

        val job = Job()

        val scope = CoroutineScope(
            coroutineContext + job
        )

        val repository =
            FakeSavedGameRepository(
                saveDelayMillis = 2L
            )

        val coordinator =
            GameSaveCoordinator(
                repository = repository,
                scope = scope
            )

        try {
            withTimeout(10000L) {
                block(
                    coordinator,
                    repository
                )
            }

        } finally {
            job.cancelAndJoin()
        }
    }

    @Test
    fun shouldLoadLatestPendingSave() =
        withCoordinator { coordinator, _ ->

            coordinator.save(createGame(4L))
            coordinator.save(createGame(12L))

            val loaded = coordinator.load()

            assertEquals(
                12L,
                loaded?.currentState?.score
            )
        }

    @Test
    fun shouldReturnNullAfterPendingClear() =
        withCoordinator { coordinator, _ ->

            coordinator.save(createGame(4L))
            coordinator.clear()

            assertNull(
                coordinator.load()
            )
        }

    @Test
    fun shouldWaitForDiscardCompletion() =
        withCoordinator { coordinator, repository ->

            coordinator.save(createGame(4L))

            coordinator.clearAndAwait()

            assertNull(
                repository.savedGame
            )

            assertEquals(
                1,
                repository.clearCount
            )
        }

    @Test
    fun shouldLoadGameAfterClearAndNewSave() =
        withCoordinator { coordinator, _ ->

            coordinator.save(createGame(4L))
            coordinator.clear()
            coordinator.save(createGame(128L))

            val loaded = coordinator.load()

            assertEquals(
                128L,
                loaded?.currentState?.score
            )
        }

    @Test
    fun shouldHandleRepeatedClearCommands() =
        withCoordinator { coordinator, repository ->

            coordinator.save(createGame(128L))

            coordinator.clear()
            coordinator.clear()
            coordinator.clear()

            coordinator.awaitIdle()

            assertNull(repository.savedGame)

            assertEquals(
                3,
                repository.clearCount
            )

            assertNull(
                coordinator.lastError.value
            )
        }

    @Test
    fun shouldPreserveNewestGameAfterRepeatedReplacement() =
        withCoordinator { coordinator, repository ->

            repeat(20) { index ->

                coordinator.save(
                    createGame(
                        index.toLong() * 4L
                    )
                )

                coordinator.clear()
            }

            coordinator.save(
                createGame(2048L)
            )

            coordinator.awaitIdle()

            assertEquals(
                2048L,
                repository.savedGame
                    ?.currentState?.score
            )

            assertEquals(
                20,
                repository.clearCount
            )

            assertEquals(
                21,
                repository.saveCount
            )
        }

    @Test
    fun shouldNotModifyGameDuringRepeatedLoading() =
        withCoordinator { coordinator, repository ->

            coordinator.save(
                createGame(128L)
            )

            repeat(10) {

                val game = coordinator.load()

                assertEquals(
                    128L,
                    game?.currentState?.score
                )
            }

            assertEquals(
                1,
                repository.saveCount
            )

            assertEquals(
                0,
                repository.clearCount
            )
        }

    @Test
    fun shouldAllowSavingLowerCurrentScoreAfterUndo() =
        withCoordinator { coordinator, repository ->

            coordinator.save(createGame(128L))
            coordinator.save(createGame(256L))
            coordinator.save(createGame(128L))

            coordinator.awaitIdle()

            assertEquals(
                128L,
                repository.savedGame
                    ?.currentState?.score
            )

            assertEquals(
                listOf(
                    "SAVE:128",
                    "SAVE:256",
                    "SAVE:128"
                ),
                repository.operations
            )
        }
}