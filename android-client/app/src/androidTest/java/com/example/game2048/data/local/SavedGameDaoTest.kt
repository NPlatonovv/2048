package com.example.game2048.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.data.local.dao.SavedGameDao
import com.example.game2048.data.local.entity.SavedGameEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SavedGameDaoTest {

    private lateinit var database: GameDatabase

    private lateinit var dao: SavedGameDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        database = Room.inMemoryDatabaseBuilder(
            context,
            GameDatabase::class.java
        ).build()

        dao = database.savedGameDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun shouldHaveNoSavedGameInitially() = runBlocking {
        assertNull(dao.get())

        assertNull(
            dao.observe().first()
        )
    }

    @Test
    fun shouldSaveAndRetrieveGame() = runBlocking {
        val game = createGame()

        dao.save(game)

        assertEquals(
            game,
            dao.get()
        )
    }

    @Test
    fun shouldReplacePreviousSavedGame() = runBlocking {
        val first = createGame(
            score = 24L
        )

        val second = createGame(
            score = 128L
        )

        dao.save(first)
        dao.save(second)

        assertEquals(
            second,
            dao.get()
        )

        assertEquals(
            1,
            dao.clear()
        )
    }

    @Test
    fun shouldSavePreviousStateForUndo() = runBlocking {
        val game = createGame(
            previousStateJson = """{"score":16}"""
        )

        dao.save(game)

        assertEquals(
            """{"score":16}""",
            dao.get()?.previousStateJson
        )
    }

    @Test
    fun shouldAllowSavedGameWithoutUndo() = runBlocking {
        val game = createGame(
            previousStateJson = null
        )

        dao.save(game)

        assertNotNull(dao.get())

        assertNull(
            dao.get()?.previousStateJson
        )
    }

    @Test
    fun shouldClearSavedGame() = runBlocking {
        dao.save(createGame())

        assertEquals(
            1,
            dao.clear()
        )

        assertNull(dao.get())

        assertNull(
            dao.observe().first()
        )
    }

    @Test
    fun shouldReturnZeroWhenClearingEmptyStorage() =
        runBlocking {

            assertEquals(
                0,
                dao.clear()
            )
        }

    private fun createGame(
        score: Long = 24L,
        previousStateJson: String? = null
    ): SavedGameEntity {

        return SavedGameEntity(
            boardId = "square-4",
            boardSnapshotJson =
                """{"gridType":"SQUARE"}""",
            currentStateJson =
                """{"score":$score}""",
            previousStateJson = previousStateJson,
            updatedAt = 1000L
        )
    }
}