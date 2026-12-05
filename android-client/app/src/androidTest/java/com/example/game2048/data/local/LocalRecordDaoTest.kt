package com.example.game2048.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.data.local.dao.LocalRecordDao
import com.example.game2048.data.local.entity.LocalRecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalRecordDaoTest {

    private lateinit var database: GameDatabase

    private lateinit var dao: LocalRecordDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        database = Room.inMemoryDatabaseBuilder(
            context,
            GameDatabase::class.java
        ).build()

        dao = database.localRecordDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun shouldHaveNoRecordsInitially() = runBlocking {
        assertNull(
            dao.find("square-4", "geometry-A")
        )

        assertTrue(
            dao.observeAll().first().isEmpty()
        )
    }

    @Test
    fun shouldInsertFirstRecord() = runBlocking {
        val record = createRecord()

        assertTrue(
            dao.recordBest(record)
        )

        assertEquals(
            record,
            dao.find(
                record.boardId,
                record.geometryKey
            )
        )
    }

    @Test
    fun shouldUpdateRecordWhenScoreIsGreater() =
        runBlocking {

            val original = createRecord(
                score = 100L
            )

            val improved = createRecord(
                score = 200L,
                achievedAt = 2000L
            )

            dao.recordBest(original)

            assertTrue(
                dao.recordBest(improved)
            )

            assertEquals(
                improved,
                dao.find(
                    original.boardId,
                    original.geometryKey
                )
            )
        }

    @Test
    fun shouldPreserveGreaterExistingRecord() =
        runBlocking {

            val original = createRecord(
                score = 200L
            )

            val smaller = createRecord(
                score = 100L
            )

            dao.recordBest(original)

            assertFalse(
                dao.recordBest(smaller)
            )

            assertEquals(
                original,
                dao.find(
                    original.boardId,
                    original.geometryKey
                )
            )
        }

    @Test
    fun shouldPreserveAchievementTimeForEqualScore() =
        runBlocking {

            val original = createRecord(
                score = 200L,
                achievedAt = 1000L
            )

            val equal = createRecord(
                score = 200L,
                achievedAt = 5000L
            )

            dao.recordBest(original)

            assertFalse(
                dao.recordBest(equal)
            )

            assertEquals(
                original,
                dao.find(
                    original.boardId,
                    original.geometryKey
                )
            )
        }

    @Test
    fun shouldKeepSeparateRecordsForDifferentGeometries() =
        runBlocking {

            val first = createRecord(
                geometryKey = "geometry-A",
                score = 100L
            )

            val second = createRecord(
                geometryKey = "geometry-B",
                score = 200L
            )

            dao.recordBest(first)
            dao.recordBest(second)

            assertEquals(
                setOf(first, second),
                dao.observeAll().first().toSet()
            )
        }

    @Test
    fun shouldKeepSeparateRecordsForDifferentBoardIds() =
        runBlocking {

            val first = createRecord(
                boardId = "board-1"
            )

            val second = createRecord(
                boardId = "board-2"
            )

            dao.recordBest(first)
            dao.recordBest(second)

            assertEquals(
                2,
                dao.observeAll().first().size
            )
        }

    @Test
    fun shouldObserveStoredRecord() = runBlocking {
        val record = createRecord()

        dao.recordBest(record)

        assertEquals(
            record,
            dao.observe(
                record.boardId,
                record.geometryKey
            ).first()
        )
    }

    @Test
    fun shouldSortRecordsByScoreAndAchievementTime() =
        runBlocking {

            val first = createRecord(
                boardId = "board-1",
                score = 100L
            )

            val second = createRecord(
                boardId = "board-2",
                score = 200L,
                achievedAt = 2000L
            )

            val third = createRecord(
                boardId = "board-3",
                score = 200L,
                achievedAt = 1000L
            )

            dao.recordBest(first)
            dao.recordBest(second)
            dao.recordBest(third)

            assertEquals(
                listOf(third, second, first),
                dao.observeAll().first()
            )
        }

    @Test
    fun shouldPreserveMaximumScoreDuringConcurrentUpdates() =
        runBlocking {

            coroutineScope {
                repeat(100) { index ->

                    launch(Dispatchers.Default) {

                        dao.recordBest(
                            createRecord(
                                score = index.toLong() * 10L
                            )
                        )
                    }
                }
            }

            val record = dao.find(
                "square-4",
                "geometry-A"
            )

            assertNotNull(record)

            assertEquals(
                990L,
                record!!.bestScore
            )

            assertEquals(
                1,
                dao.observeAll().first().size
            )
        }

    private fun createRecord(
        boardId: String = "square-4",
        geometryKey: String = "geometry-A",
        score: Long = 100L,
        achievedAt: Long = 1000L
    ): LocalRecordEntity {

        return LocalRecordEntity(
            boardId = boardId,
            geometryKey = geometryKey,
            bestScore = score,
            achievedAt = achievedAt
        )
    }
}