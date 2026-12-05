package com.example.game2048.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.data.local.dao.CustomBoardDao
import com.example.game2048.data.local.entity.CustomBoardEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class CustomBoardDaoTest {

    private lateinit var database: GameDatabase

    private lateinit var dao: CustomBoardDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        database = Room.inMemoryDatabaseBuilder(
            context,
            GameDatabase::class.java
        ).build()

        dao = database.customBoardDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun shouldHaveEmptyInitialBoardList() = runBlocking {
        assertTrue(
            dao.observeAll().first().isEmpty()
        )
    }

    @Test
    fun shouldInsertAndRetrieveBoard() = runBlocking {
        val board = createBoard()

        dao.insert(board)

        assertEquals(
            board,
            dao.findById(board.id)
        )
    }

    @Test
    fun shouldReturnNullForMissingBoard() = runBlocking {
        assertNull(
            dao.findById("unknown-id")
        )
    }

    @Test
    fun shouldObserveInsertedBoards() = runBlocking {
        val first = createBoard(
            title = "First Board"
        )

        val second = createBoard(
            title = "Second Board"
        )

        dao.insert(first)
        dao.insert(second)

        assertEquals(
            setOf(first, second),
            dao.observeAll().first().toSet()
        )
    }

    @Test
    fun shouldReturnBoardsInCreationOrder() = runBlocking {
        val first = createBoard(
            createdAt = 1000L
        )

        val second = createBoard(
            createdAt = 2000L
        )

        dao.insert(second)
        dao.insert(first)

        assertEquals(
            listOf(first, second),
            dao.observeAll().first()
        )
    }

    @Test
    fun shouldUpdateDraftWithoutChangingIdentity() =
        runBlocking {

            val original = createBoard()

            dao.insert(original)

            val updatedRows = dao.updateDraft(
                id = original.id,
                title = "Updated Board",
                gridType = "HEXAGONAL",
                cellsJson = HEXAGONAL_CELLS,
                updatedAt = 5000L
            )

            val updated = requireNotNull(
                dao.findById(original.id)
            )

            assertEquals(1, updatedRows)
            assertEquals(original.id, updated.id)
            assertEquals("Updated Board", updated.title)
            assertEquals("HEXAGONAL", updated.gridType)
            assertEquals(HEXAGONAL_CELLS, updated.cellsJson)
            assertEquals(original.status, updated.status)
            assertEquals(original.createdAt, updated.createdAt)
            assertEquals(5000L, updated.updatedAt)

            assertEquals(
                1,
                dao.observeAll().first().size
            )
        }

    @Test
    fun shouldNotCreateBoardWhenUpdatingMissingDraft() =
        runBlocking {

            val updatedRows = dao.updateDraft(
                id = "unknown-id",
                title = "Updated Board",
                gridType = "SQUARE",
                cellsJson = SQUARE_CELLS,
                updatedAt = 5000L
            )

            assertEquals(0, updatedRows)

            assertTrue(
                dao.observeAll().first().isEmpty()
            )
        }

    @Test
    fun shouldNotUpdatePublishedBoard() = runBlocking {
        val board = createBoard(
            status = "PUBLISHED"
        )

        dao.insert(board)

        val updatedRows = dao.updateDraft(
            id = board.id,
            title = "Updated Board",
            gridType = "HEXAGONAL",
            cellsJson = HEXAGONAL_CELLS,
            updatedAt = 5000L
        )

        assertEquals(0, updatedRows)

        assertEquals(
            board,
            dao.findById(board.id)
        )
    }

    @Test
    fun shouldNotUpdateHiddenBoard() = runBlocking {
        val board = createBoard(
            status = "HIDDEN"
        )

        dao.insert(board)

        val updatedRows = dao.updateDraft(
            id = board.id,
            title = "Updated Board",
            gridType = board.gridType,
            cellsJson = board.cellsJson,
            updatedAt = 5000L
        )

        assertEquals(0, updatedRows)

        assertEquals(
            board,
            dao.findById(board.id)
        )
    }

    @Test
    fun shouldDeleteExistingDraft() = runBlocking {
        val board = createBoard()

        dao.insert(board)

        assertEquals(
            1,
            dao.deleteDraft(board.id)
        )

        assertNull(
            dao.findById(board.id)
        )
    }

    @Test
    fun shouldNotDeletePublishedOrHiddenBoards() =
        runBlocking {

            val published = createBoard(
                status = "PUBLISHED"
            )

            val hidden = createBoard(
                status = "HIDDEN"
            )

            dao.insert(published)
            dao.insert(hidden)

            assertEquals(
                0,
                dao.deleteDraft(published.id)
            )

            assertEquals(
                0,
                dao.deleteDraft(hidden.id)
            )

            assertEquals(
                2,
                dao.observeAll().first().size
            )
        }

    @Test
    fun shouldPreserveOtherBoardsAfterDeletion() =
        runBlocking {

            val first = createBoard()
            val second = createBoard()

            dao.insert(first)
            dao.insert(second)

            dao.deleteDraft(first.id)

            assertEquals(
                listOf(second),
                dao.observeAll().first()
            )
        }

    private fun createBoard(
        title: String = "My Board",
        status: String = "DRAFT",
        createdAt: Long = 1000L
    ): CustomBoardEntity {

        return CustomBoardEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            gridType = "SQUARE",
            status = status,
            cellsJson = SQUARE_CELLS,
            createdAt = createdAt,
            updatedAt = createdAt
        )
    }

    companion object {

        private const val SQUARE_CELLS =
            """[{"x":0,"y":0},{"x":1,"y":0},{"x":2,"y":0},{"x":0,"y":1},{"x":2,"y":1},{"x":0,"y":2},{"x":1,"y":2},{"x":2,"y":2}]"""

        private const val HEXAGONAL_CELLS =
            """[{"x":0,"y":0},{"x":1,"y":0},{"x":1,"y":-1},{"x":0,"y":-1},{"x":-1,"y":0},{"x":-1,"y":1},{"x":0,"y":1}]"""
    }
}