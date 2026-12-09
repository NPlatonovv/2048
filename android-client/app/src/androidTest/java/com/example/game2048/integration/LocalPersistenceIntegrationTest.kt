package com.example.game2048.integration

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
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
import com.example.game2048.data.game.GameSaveCoordinator
import com.example.game2048.data.game.RoomLocalRecordRepository
import com.example.game2048.data.game.RoomSavedGameRepository
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.data.settings.DataStoreSettingsRepository
import com.example.game2048.domain.board.BoardRecordKey
import com.example.game2048.domain.board.BoardSnapshot
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.PlayableBoard
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.domain.game.SavedGame
import com.example.game2048.domain.settings.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Random
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class LocalPersistenceIntegrationTest {

    private lateinit var context: Context

    private lateinit var databaseName: String

    private lateinit var settingsFile: File

    private var storage: TestStorage? = null

    @Before
    fun setUp() {

        context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        val identifier = UUID.randomUUID().toString()

        databaseName =
            "integration_$identifier.db"

        settingsFile = File(
            context.cacheDir,
            "integration_$identifier.preferences_pb"
        )

        storage = openStorage()
    }

    @After
    fun tearDown() = runBlocking {

        try {
            storage?.close()
        } finally {
            storage = null
            context.deleteDatabase(databaseName)
            settingsFile.delete()
        }

        Unit
    }

    @Test
    fun shouldRestoreAllLocalDataAfterReopening() =
        runBlocking {

            val initial = requireNotNull(storage)

            val customBoard = createCustomBoard()

            val key = BoardRecordKey.from(customBoard)

            val game = createSavedGame(customBoard)

            initial.boards.createDraft(customBoard)

            initial.settings.setThemeMode(
                ThemeMode.DARK
            )

            initial.coordinator.recordBest(
                key,
                512L
            )

            initial.coordinator.save(game)

            val restored = reopenStorage()

            val restoredBoard = requireNotNull(
                restored.boards.findById(
                    customBoard.id
                )
            )

            assertEquals(
                customBoard.title,
                restoredBoard.title
            )

            assertEquals(
                customBoard.definition.cells,
                restoredBoard.definition.cells
            )

            assertEquals(
                512L,
                restored.records.getBestScore(key)
            )

            assertEquals(
                ThemeMode.DARK,
                restored.settings.settings.first()
                    .themeMode
            )

            val restoredGame = requireNotNull(
                restored.coordinator.load()
            )

            assertGamesEqual(
                game,
                restoredGame
            )
        }

    @Test
    fun shouldRestoreEveryStandardBoardGame() =
        runBlocking {

            for (board in StandardBoard.entries) {

                val current = requireNotNull(storage)

                val engine = GameEngine(
                    TileSpawner(Random(42L))
                )

                engine.startNewGame(
                    board.definition
                )

                val game = SavedGame(
                    board = BoardSnapshot.from(board),
                    currentState = engine.getState()
                )

                current.coordinator.save(game)

                val restored = reopenStorage()

                val restoredGame = requireNotNull(
                    restored.coordinator.load()
                )

                assertGamesEqual(
                    game,
                    restoredGame
                )
            }
        }

    @Test
    fun shouldRestoreUndoAndPersistItsExecution() =
        runBlocking {

            val board = StandardBoard.SQUARE_4

            val initial = requireNotNull(storage)

            val original = createSavedGame(board)

            initial.coordinator.save(original)

            initial.coordinator.recordBest(
                BoardRecordKey.from(board),
                4L
            )

            val restored = reopenStorage()

            val savedGame = requireNotNull(
                restored.coordinator.load()
            )

            val engine = GameEngine()

            engine.restoreGame(
                savedGame.currentState,
                savedGame.previousState
            )

            assertTrue(engine.canUndo())

            assertTrue(engine.undo())

            assertStatesEqual(
                original.previousState!!,
                engine.getState()
            )

            assertFalse(engine.canUndo())

            restored.coordinator.save(
                SavedGame(
                    board = savedGame.board,
                    currentState = engine.getState(),
                    previousState =
                        engine.getPreviousState()
                )
            )

            val reopened = reopenStorage()

            val afterUndo = requireNotNull(
                reopened.coordinator.load()
            )

            assertStatesEqual(
                original.previousState!!,
                afterUndo.currentState
            )

            assertNull(
                afterUndo.previousState
            )

            assertEquals(
                4L,
                reopened.records.getBestScore(
                    BoardRecordKey.from(board)
                )
            )
        }

    @Test
    fun shouldPreserveSavedGameAfterBoardEditing() =
        runBlocking {

            val initial = requireNotNull(storage)

            val original = createCustomBoard()

            initial.boards.createDraft(original)

            val game = createSavedGame(original)

            initial.coordinator.save(game)

            val edited = original.edit(
                name = "Edited Board",
                gridType = GridType.HEXAGONAL,
                cells = BoardFactory.hexagonal(2).cells
            )

            assertTrue(
                initial.boards.updateDraft(edited)
            )

            val restored = reopenStorage()

            val restoredBoard = requireNotNull(
                restored.boards.findById(original.id)
            )

            assertEquals(
                GridType.HEXAGONAL,
                restoredBoard.gridType
            )

            assertEquals(
                19,
                restoredBoard.cellCount
            )

            val restoredGame = requireNotNull(
                restored.coordinator.load()
            )

            assertGamesEqual(
                game,
                restoredGame
            )

            assertEquals(
                GridType.SQUARE,
                restoredGame.board.gridType
            )

            assertEquals(
                8,
                restoredGame.board.cellCount
            )
        }

    @Test
    fun shouldPreserveGameAndRecordAfterBoardDeletion() =
        runBlocking {

            val initial = requireNotNull(storage)

            val board = createCustomBoard()

            val key = BoardRecordKey.from(board)

            val game = createSavedGame(board)

            initial.boards.createDraft(board)

            initial.coordinator.save(game)

            initial.coordinator.recordBest(
                key,
                128L
            )

            assertTrue(
                initial.boards.deleteDraft(board.id)
            )

            val restored = reopenStorage()

            assertNull(
                restored.boards.findById(board.id)
            )

            assertEquals(
                128L,
                restored.records.getBestScore(key)
            )

            assertGamesEqual(
                game,
                requireNotNull(
                    restored.coordinator.load()
                )
            )
        }

    @Test
    fun shouldPreserveIndependentGeometryRecords() =
        runBlocking {

            val initial = requireNotNull(storage)

            val original = createCustomBoard()

            initial.boards.createDraft(original)

            val edited = original.edit(
                name = original.title,
                gridType = GridType.SQUARE,
                cells = BoardFactory.square(3).cells
            )

            val originalKey =
                BoardRecordKey.from(original)

            val editedKey =
                BoardRecordKey.from(edited)

            initial.coordinator.recordBest(
                originalKey,
                128L
            )

            assertTrue(
                initial.boards.updateDraft(edited)
            )

            initial.coordinator.recordBest(
                editedKey,
                512L
            )

            val restored = reopenStorage()

            assertEquals(
                128L,
                restored.records.getBestScore(
                    originalKey
                )
            )

            assertEquals(
                512L,
                restored.records.getBestScore(
                    editedKey
                )
            )

            assertNotEquals(
                originalKey,
                editedKey
            )
        }

    @Test
    fun shouldPreserveRecordsAndSettingsAfterGameClear() =
        runBlocking {

            val initial = requireNotNull(storage)

            val board = createCustomBoard()

            val key = BoardRecordKey.from(board)

            initial.boards.createDraft(board)

            initial.coordinator.save(
                createSavedGame(board)
            )

            initial.coordinator.recordBest(
                key,
                256L
            )

            initial.settings.setThemeMode(
                ThemeMode.LIGHT
            )

            initial.coordinator.clearAndAwait()

            val restored = reopenStorage()

            assertNull(
                restored.coordinator.load()
            )

            assertEquals(
                256L,
                restored.records.getBestScore(key)
            )

            assertEquals(
                ThemeMode.LIGHT,
                restored.settings.settings.first()
                    .themeMode
            )

            assertNotNull(
                restored.boards.findById(board.id)
            )
        }

    @Test
    fun shouldPreserveGameWhenThemeChanges() =
        runBlocking {

            val initial = requireNotNull(storage)

            val game = createSavedGame(
                StandardBoard.SQUARE_4
            )

            initial.coordinator.save(game)

            initial.settings.setThemeMode(
                ThemeMode.DARK
            )

            initial.settings.setThemeMode(
                ThemeMode.LIGHT
            )

            initial.settings.setThemeMode(
                ThemeMode.SYSTEM
            )

            val restored = reopenStorage()

            assertEquals(
                ThemeMode.SYSTEM,
                restored.settings.settings.first()
                    .themeMode
            )

            assertGamesEqual(
                game,
                requireNotNull(
                    restored.coordinator.load()
                )
            )
        }

    @Test
    fun shouldRestoreVictoryAndFinishGame() =
        runBlocking {

            val initial = requireNotNull(storage)

            val board = StandardBoard.SQUARE_4

            val key = BoardRecordKey.from(board)

            val victory = GameState(
                board.definition,
                mapOf(
                    CellPosition(0, 0) to 2048L,
                    CellPosition(1, 0) to 2L
                ),
                2048L,
                true,
                GameStatus.VICTORY
            )

            initial.coordinator.save(
                SavedGame(
                    board = BoardSnapshot.from(board),
                    currentState = victory
                )
            )

            initial.coordinator.recordBest(
                key,
                2048L
            )

            val restored = reopenStorage()

            val game = requireNotNull(
                restored.coordinator.load()
            )

            val engine = GameEngine()

            engine.restoreGame(
                game.currentState,
                game.previousState
            )

            assertEquals(
                GameStatus.VICTORY,
                engine.getState().status
            )

            assertTrue(engine.finishGame())

            assertEquals(
                GameStatus.FINISHED,
                engine.getState().status
            )

            restored.coordinator.clear()

            val reopened = reopenStorage()

            assertNull(
                reopened.coordinator.load()
            )

            assertEquals(
                2048L,
                reopened.records.getBestScore(key)
            )
        }

    @Test
    fun shouldPreserveLatestGameDuringRapidUpdates() =
        runBlocking {

            val initial = requireNotNull(storage)

            val board = StandardBoard.SQUARE_4

            val key = BoardRecordKey.from(board)

            repeat(100) { index ->

                val score = index.toLong() * 4L

                val game = createSavedGame(
                    board = board,
                    score = score
                )

                initial.coordinator.recordBest(
                    key,
                    score
                )

                initial.coordinator.save(game)
            }

            val restored = reopenStorage()

            val game = requireNotNull(
                restored.coordinator.load()
            )

            assertEquals(
                396L,
                game.currentState.score
            )

            assertEquals(
                396L,
                restored.records.getBestScore(key)
            )
        }

    @Test
    fun shouldNotDecreaseRecordWhenLowerScoreIsSaved() =
        runBlocking {

            val initial = requireNotNull(storage)

            val board = StandardBoard.SQUARE_4

            val key = BoardRecordKey.from(board)

            initial.coordinator.recordBest(
                key,
                512L
            )

            initial.coordinator.recordBest(
                key,
                128L
            )

            initial.coordinator.save(
                createSavedGame(
                    board,
                    score = 128L
                )
            )

            val restored = reopenStorage()

            assertEquals(
                512L,
                restored.records.getBestScore(key)
            )

            assertEquals(
                128L,
                restored.coordinator.load()
                    ?.currentState?.score
            )
        }

    @Test
    fun shouldContinueRestoredHexagonalGame() =
        runBlocking {

            val initial = requireNotNull(storage)

            val board = StandardBoard.HEX_19

            val game = SavedGame(
                board = BoardSnapshot.from(board),
                currentState = GameState(
                    board.definition,
                    mapOf(
                        CellPosition(0, 0) to 2L,
                        CellPosition(1, 0) to 2L
                    ),
                    0L,
                    false,
                    GameStatus.ACTIVE
                )
            )

            initial.coordinator.save(game)

            val restored = reopenStorage()

            val savedGame = requireNotNull(
                restored.coordinator.load()
            )

            val engine = GameEngine(
                TileSpawner(Random(42L))
            )

            engine.restoreGame(
                savedGame.currentState,
                savedGame.previousState
            )

            assertTrue(
                engine.move(Direction.LEFT)
            )

            assertEquals(
                4L,
                engine.getState().score
            )

            assertTrue(
                engine.getState().tiles.keys.all {
                    board.definition.contains(it)
                }
            )

            assertTrue(engine.canUndo())

            assertTrue(engine.undo())

            assertStatesEqual(
                savedGame.currentState,
                engine.getState()
            )
        }

    private fun openStorage(): TestStorage {

        return TestStorage(
            context = context,
            databaseName = databaseName,
            settingsFile = settingsFile
        )
    }

    @Test
    fun shouldRestoreMaximumSquareBoardGame() = runBlocking {
        val initial = requireNotNull(storage)
        val cells = buildSet {
            for (x in 0..8) for (y in 0..8) add(CellPosition(x, y))
        }
        val board = CustomBoard.createDraft("Maximum Square", GridType.SQUARE, cells)
        initial.boards.createDraft(board)
        val game = createSavedGame(board)
        initial.coordinator.save(game)

        val restored = reopenStorage()
        val restoredBoard = requireNotNull(restored.boards.findById(board.id))
        assertEquals(81, restoredBoard.cellCount)
        assertEquals(cells, restoredBoard.definition.cells)
        assertGamesEqual(game, requireNotNull(restored.coordinator.load()))
    }

    private suspend fun reopenStorage(): TestStorage {

        val previous = requireNotNull(storage)

        withTimeout(15000L) {
            previous.coordinator.awaitIdle()
        }

        assertNull(
            previous.coordinator.lastError.value
        )

        assertNull(
            previous.coordinator.lastRecordError.value
        )

        storage = null

        previous.close()

        return openStorage().also {
            storage = it
        }
    }

    private fun createCustomBoard(): CustomBoard {

        return CustomBoard.createDraft(
            name = "Square Ring",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells -
                    CellPosition(1, 1)
        )
    }

    private fun createSavedGame(
        board: PlayableBoard,
        score: Long = 4L
    ): SavedGame {

        val snapshot = BoardSnapshot.from(board)

        val previous = GameState(
            snapshot.definition,
            mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            ),
            0L,
            false,
            GameStatus.ACTIVE
        )

        val current = GameState(
            snapshot.definition,
            mapOf(
                CellPosition(0, 0) to 4L,
                CellPosition(2, 2) to 2L
            ),
            score,
            false,
            GameStatus.ACTIVE
        )

        return SavedGame(
            board = snapshot,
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

            assertStatesEqual(
                expected.previousState,
                requireNotNull(actual.previousState)
            )
        }
    }

    private fun assertStatesEqual(
        expected: GameState,
        actual: GameState
    ) {

        assertEquals(
            expected.tiles,
            actual.tiles
        )

        assertEquals(
            expected.score,
            actual.score
        )

        assertEquals(
            expected.status,
            actual.status
        )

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

    private class TestStorage(
        context: Context,
        databaseName: String,
        settingsFile: File
    ) {

        private val database = Room.databaseBuilder(
            context,
            GameDatabase::class.java,
            databaseName
        ).build()

        private val job = SupervisorJob()

        private val scope = CoroutineScope(
            job + Dispatchers.IO
        )

        private val dataStore =
            PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = {
                    settingsFile
                }
            )

        val boards =
            RoomBoardRepository(database)

        val records =
            RoomLocalRecordRepository(
                database.localRecordDao()
            )

        val games =
            RoomSavedGameRepository(
                database.savedGameDao()
            )

        val settings =
            DataStoreSettingsRepository(dataStore)

        val coordinator =
            GameSaveCoordinator(
                repository = games,
                scope = scope,
                recordRepository = records
            )

        suspend fun close() {

            try {
                job.cancelAndJoin()
            } finally {
                database.close()
            }
        }
    }
}