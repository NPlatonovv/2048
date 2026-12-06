package com.example.game2048.data.game

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.data.local.serialization.BoardGeometryKeyCodec
import com.example.game2048.domain.board.BoardRecordKey
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.StandardBoard
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomLocalRecordRepositoryTest {

    private lateinit var database: GameDatabase

    private lateinit var repository:
            RoomLocalRecordRepository

    private val key = BoardRecordKey.from(
        StandardBoard.SQUARE_4
    )

    @Before
    fun setUp() {

        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        database = Room.inMemoryDatabaseBuilder(
            context,
            GameDatabase::class.java
        ).build()

        repository = RoomLocalRecordRepository(
            dao = database.localRecordDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun shouldReturnZeroForMissingRecord() =
        runBlocking {

            assertEquals(
                0L,
                repository.getBestScore(key)
            )
        }

    @Test
    fun shouldSaveFirstRecord() =
        runBlocking {

            assertTrue(
                repository.recordBest(
                    key,
                    128L,
                    1000L
                )
            )

            assertEquals(
                128L,
                repository.getBestScore(key)
            )
        }

    @Test
    fun shouldUpdateHigherRecord() =
        runBlocking {

            repository.recordBest(
                key,
                128L,
                1000L
            )

            assertTrue(
                repository.recordBest(
                    key,
                    256L,
                    2000L
                )
            )

            assertEquals(
                256L,
                repository.getBestScore(key)
            )
        }

    @Test
    fun shouldIgnoreLowerRecord() =
        runBlocking {

            repository.recordBest(
                key,
                256L,
                1000L
            )

            assertFalse(
                repository.recordBest(
                    key,
                    128L,
                    2000L
                )
            )

            assertEquals(
                256L,
                repository.getBestScore(key)
            )
        }

    @Test
    fun shouldPreserveTimestampForEqualRecord() =
        runBlocking {

            repository.recordBest(
                key,
                256L,
                1000L
            )

            assertFalse(
                repository.recordBest(
                    key,
                    256L,
                    2000L
                )
            )

            val entity = requireNotNull(
                database.localRecordDao().find(
                    boardId = key.boardId,
                    geometryKey =
                        BoardGeometryKeyCodec.encode(key)
                )
            )

            assertEquals(
                1000L,
                entity.achievedAt
            )
        }

    @Test
    fun shouldNotCreateRecordForZeroScore() =
        runBlocking {

            assertFalse(
                repository.recordBest(
                    key,
                    0L,
                    1000L
                )
            )

            assertNull(
                database.localRecordDao().find(
                    boardId = key.boardId,
                    geometryKey =
                        BoardGeometryKeyCodec.encode(key)
                )
            )
        }

    @Test
    fun shouldRejectNegativeScore() =
        runBlocking {

            try {
                repository.recordBest(
                    key,
                    -1L,
                    1000L
                )

                fail("Expected IllegalArgumentException")

            } catch (_: IllegalArgumentException) {
                assertEquals(
                    0L,
                    repository.getBestScore(key)
                )
            }
        }

    @Test
    fun shouldKeepIndependentStandardBoardRecords() =
        runBlocking {

            val anotherKey = BoardRecordKey.from(
                StandardBoard.HEX_19
            )

            repository.recordBest(
                key,
                128L,
                1000L
            )

            repository.recordBest(
                anotherKey,
                512L,
                2000L
            )

            assertEquals(
                128L,
                repository.getBestScore(key)
            )

            assertEquals(
                512L,
                repository.getBestScore(anotherKey)
            )
        }

    @Test
    fun shouldPreserveRecordAfterBoardRenaming() =
        runBlocking {

            val original = createCustomBoard()

            val renamed = original.edit(
                name = "Renamed Board",
                gridType = original.gridType,
                cells = original.definition.cells
            )

            repository.recordBest(
                BoardRecordKey.from(original),
                128L,
                1000L
            )

            assertEquals(
                128L,
                repository.getBestScore(
                    BoardRecordKey.from(renamed)
                )
            )
        }

    @Test
    fun shouldKeepIndependentRecordsForEditedGeometry() =
        runBlocking {

            val original = createCustomBoard()

            val edited = original.edit(
                name = original.title,
                gridType = original.gridType,
                cells = original.definition.cells -
                        CellPosition(1, 1)
            )

            val originalKey =
                BoardRecordKey.from(original)

            val editedKey =
                BoardRecordKey.from(edited)

            repository.recordBest(
                originalKey,
                128L,
                1000L
            )

            repository.recordBest(
                editedKey,
                256L,
                2000L
            )

            assertEquals(
                128L,
                repository.getBestScore(originalKey)
            )

            assertEquals(
                256L,
                repository.getBestScore(editedKey)
            )

            val reverted = edited.edit(
                name = edited.title,
                gridType = original.gridType,
                cells = original.definition.cells
            )

            assertEquals(
                128L,
                repository.getBestScore(
                    BoardRecordKey.from(reverted)
                )
            )
        }

    @Test
    fun shouldObserveUpdatedBestScore() =
        runBlocking {

            val observed = async {

                withTimeout(5000L) {
                    repository.observeBestScore(key)
                        .first { it == 512L }
                }
            }

            repository.recordBest(
                key,
                512L,
                1000L
            )

            assertEquals(
                512L,
                observed.await()
            )
        }

    @Test
    fun shouldPersistRecordAfterDatabaseReopening() =
        runBlocking {

            val context = InstrumentationRegistry
                .getInstrumentation()
                .targetContext

            val databaseName =
                "local_record_test_${UUID.randomUUID()}.db"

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
                    RoomLocalRecordRepository(
                        first.localRecordDao()
                    ).recordBest(
                        key,
                        1024L,
                        1000L
                    )

                } finally {
                    first.close()
                }

                val second = openDatabase()

                try {
                    assertEquals(
                        1024L,
                        RoomLocalRecordRepository(
                            second.localRecordDao()
                        ).getBestScore(key)
                    )

                } finally {
                    second.close()
                }

            } finally {
                context.deleteDatabase(databaseName)
            }

            Unit
        }

    private fun createCustomBoard(): CustomBoard {

        return CustomBoard.createDraft(
            name = "My Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )
    }
}