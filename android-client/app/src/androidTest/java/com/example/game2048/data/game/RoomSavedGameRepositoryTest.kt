package com.example.game2048.data.game

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.Direction
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.core.GridType
import com.example.game2048.core.TileSpawner
import com.example.game2048.data.board.RoomBoardRepository
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.domain.board.BoardSnapshot
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.domain.game.SavedGame
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Random
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomSavedGameRepositoryTest {

    private lateinit var database: GameDatabase

    private lateinit var repository:
            RoomSavedGameRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        database = Room.inMemoryDatabaseBuilder(
            context,
            GameDatabase::class.java
        ).build()

        repository = RoomSavedGameRepository(
            dao = database.savedGameDao(),
            clock = { 1000L }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun shouldReturnNullWhenNoGameIsSaved() =
        runBlocking {

            assertNull(
                repository.load()
            )
        }

    @Test
    fun shouldSaveAndLoadCompleteGame() =
        runBlocking {

            val original = createGame()

            repository.save(original)

            val restored = requireNotNull(
                repository.load()
            )

            assertGamesEqual(
                original,
                restored
            )
        }

    @Test
    fun shouldReplacePreviousSavedGame() =
        runBlocking {

            repository.save(
                createGame(score = 4L)
            )

            repository.save(
                createGame(score = 128L)
            )

            val restored = requireNotNull(
                repository.load()
            )

            assertEquals(
                128L,
                restored.currentState.score
            )
        }

    @Test
    fun shouldClearSavedGame() = runBlocking {

        repository.save(createGame())

        repository.clear()

        assertNull(repository.load())
    }

    @Test
    fun shouldRestoreGameWithoutUndo() =
        runBlocking {

            val original = createGame().copy(
                previousState = null
            )

            repository.save(original)

            val restored = requireNotNull(
                repository.load()
            )

            assertNull(restored.previousState)

            val engine = GameEngine()

            engine.restoreGame(
                restored.currentState,
                restored.previousState
            )

            assertFalse(engine.canUndo())
        }

    @Test
    fun shouldRestoreUndoInGameEngine() =
        runBlocking {

            val original = createGame()

            repository.save(original)

            val restored = requireNotNull(
                repository.load()
            )

            val engine = GameEngine()

            engine.restoreGame(
                restored.currentState,
                restored.previousState
            )

            assertTrue(engine.canUndo())
            assertTrue(engine.undo())

            assertStatesEqual(
                original.previousState!!,
                engine.getState()
            )

            assertFalse(engine.canUndo())
        }

    @Test
    fun shouldContinuePlayingRestoredGame() =
        runBlocking {

            repository.save(createGame())

            val restored = requireNotNull(
                repository.load()
            )

            val engine = GameEngine(
                TileSpawner(Random(42L))
            )

            engine.restoreGame(
                restored.currentState,
                restored.previousState
            )

            assertTrue(
                engine.move(Direction.LEFT)
            )

            assertTrue(
                engine.getState().tiles.keys.all {
                    restored.board.definition.contains(it)
                }
            )

            assertTrue(
                engine.getState().score >=
                        restored.currentState.score
            )
        }

    @Test
    fun shouldRestoreGameAfterOriginalDraftDeletion() =
        runBlocking {

            val boardRepository =
                RoomBoardRepository(database)

            val customBoard = CustomBoard.createDraft(
                name = "Square Ring",
                gridType = GridType.SQUARE,
                cells = BoardFactory.square(3).cells -
                        CellPosition(1, 1)
            )

            boardRepository.createDraft(customBoard)

            val board =
                BoardSnapshot.from(customBoard)

            val state = GameState(
                board.definition,
                mapOf(
                    CellPosition(0, 0) to 4L,
                    CellPosition(2, 2) to 2L
                ),
                4L,
                false,
                GameStatus.ACTIVE
            )

            repository.save(
                SavedGame(
                    board = board,
                    currentState = state
                )
            )

            assertTrue(
                boardRepository.deleteDraft(
                    customBoard.id
                )
            )

            assertNull(
                boardRepository.findById(
                    customBoard.id
                )
            )

            val restored = requireNotNull(
                repository.load()
            )

            assertEquals(
                customBoard.id,
                restored.board.id
            )

            assertEquals(
                customBoard.definition.cells,
                restored.board.definition.cells
            )

            val engine = GameEngine()

            engine.restoreGame(
                restored.currentState,
                restored.previousState
            )

            assertEquals(
                8,
                engine.getState().board.cellCount
            )
        }

    @Test
    fun shouldPersistGameAfterDatabaseReopening() =
        runBlocking {

            val context = InstrumentationRegistry
                .getInstrumentation()
                .targetContext

            val databaseName =
                "saved_game_test_${UUID.randomUUID()}.db"

            val original = createGame()

            fun openDatabase(): GameDatabase {
                return Room.databaseBuilder(
                    context,
                    GameDatabase::class.java,
                    databaseName
                ).build()
            }

            try {
                val first = openDatabase()

                try {
                    RoomSavedGameRepository(
                        dao = first.savedGameDao()
                    ).save(original)

                } finally {
                    first.close()
                }

                val second = openDatabase()

                try {
                    val restored = requireNotNull(
                        RoomSavedGameRepository(
                            dao = second.savedGameDao()
                        ).load()
                    )

                    assertGamesEqual(
                        original,
                        restored
                    )

                    val engine = GameEngine()

                    engine.restoreGame(
                        restored.currentState,
                        restored.previousState
                    )

                    assertTrue(engine.canUndo())
                    assertTrue(engine.undo())

                    assertStatesEqual(
                        original.previousState!!,
                        engine.getState()
                    )

                } finally {
                    second.close()
                }

            } finally {
                context.deleteDatabase(databaseName)
            }

            Unit
        }

    private fun createGame(
        score: Long = 4L
    ): SavedGame {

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
            score,
            false,
            GameStatus.ACTIVE
        )

        return SavedGame(
            board = board,
            currentState = current,
            previousState = previous
        )
    }

    private fun assertGamesEqual(
        expected: SavedGame,
        actual: SavedGame
    ) {
        assertEquals(
            expected.board.id,
            actual.board.id
        )

        assertEquals(
            expected.board.title,
            actual.board.title
        )

        assertEquals(
            expected.board.gridType,
            actual.board.gridType
        )

        assertEquals(
            expected.board.definition.cells,
            actual.board.definition.cells
        )

        assertStatesEqual(
            expected.currentState,
            actual.currentState
        )

        if (expected.previousState == null) {
            assertNull(actual.previousState)
        } else {
            assertNotNull(actual.previousState)

            assertStatesEqual(
                expected.previousState,
                actual.previousState!!
            )
        }
    }

    private fun assertStatesEqual(
        expected: GameState,
        actual: GameState
    ) {
        assertEquals(expected.score, actual.score)
        assertEquals(expected.status, actual.status)
        assertEquals(expected.tiles, actual.tiles)

        assertEquals(
            expected.isVictoryAchieved,
            actual.isVictoryAchieved
        )

        assertEquals(
            expected.board.gridType,
            actual.board.gridType
        )

        assertEquals(
            expected.board.cells,
            actual.board.cells
        )
    }
}