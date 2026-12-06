package com.example.game2048.data.board

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.data.local.mapper.CustomBoardMapper
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.domain.board.CustomBoard
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.onEach

@RunWith(AndroidJUnit4::class)
class RoomBoardRepositoryTest {

    private lateinit var database: GameDatabase

    private lateinit var repository: RoomBoardRepository

    private var currentTime = 1000L

    @Before
    fun setUp() {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        database = Room.inMemoryDatabaseBuilder(
            context,
            GameDatabase::class.java
        ).build()

        currentTime = 1000L

        repository = RoomBoardRepository(
            database = database,
            clock = { currentTime }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun shouldHaveNoBoardsInitially() = runBlocking {
        assertTrue(
            repository.boards.first().isEmpty()
        )
    }

    @Test
    fun shouldCreateAndRetrieveSquareDraft() =
        runBlocking {

            val board = createDraft()

            repository.createDraft(board)

            val restored = requireNotNull(
                repository.findById(board.id)
            )

            assertBoardsEqual(board, restored)
        }

    @Test
    fun shouldCreateAndRetrieveHexagonalDraft() =
        runBlocking {

            val board = CustomBoard.createDraft(
                name = "Honeycomb",
                gridType = GridType.HEXAGONAL,
                cells = BoardFactory.hexagonal(2).cells -
                        CellPosition(0, 0)
            )

            repository.createDraft(board)

            val restored = requireNotNull(
                repository.findById(board.id)
            )

            assertBoardsEqual(board, restored)

            assertEquals(18, restored.cellCount)
        }

    @Test
    fun shouldReturnNullForMissingBoard() = runBlocking {
        assertNull(
            repository.findById("unknown-id")
        )
    }

    @Test
    fun shouldPreserveIdAndCreationTimeAfterUpdate() =
        runBlocking {

            val original = createDraft()

            repository.createDraft(original)

            currentTime = 5000L

            val updated = original.edit(
                name = "Updated Board",
                gridType = GridType.HEXAGONAL,
                cells = BoardFactory.hexagonal(2).cells
            )

            assertTrue(
                repository.updateDraft(updated)
            )

            val restored = requireNotNull(
                repository.findById(original.id)
            )

            assertBoardsEqual(updated, restored)

            val entity = requireNotNull(
                database.customBoardDao()
                    .findById(original.id)
            )

            assertEquals(1000L, entity.createdAt)
            assertEquals(5000L, entity.updatedAt)

            assertEquals(
                1,
                repository.boards.first().size
            )
        }

    @Test
    fun shouldNotRecreateMissingDraftDuringUpdate() =
        runBlocking {

            val board = createDraft()

            assertFalse(
                repository.updateDraft(board)
            )

            assertNull(
                repository.findById(board.id)
            )

            assertTrue(
                repository.boards.first().isEmpty()
            )
        }

    @Test
    fun shouldDeleteDraft() = runBlocking {
        val board = createDraft()

        repository.createDraft(board)

        assertTrue(
            repository.deleteDraft(board.id)
        )

        assertNull(
            repository.findById(board.id)
        )

        assertTrue(
            repository.boards.first().isEmpty()
        )
    }

    @Test
    fun shouldPreserveOtherDraftsAfterDeletion() =
        runBlocking {

            val first = createDraft("First")
            val second = createDraft("Second")

            repository.createDraft(first)
            repository.createDraft(second)

            repository.deleteDraft(first.id)

            val boards = repository.boards.first()

            assertEquals(1, boards.size)

            assertBoardsEqual(
                second,
                boards.first()
            )
        }

    @Test
    fun shouldNotModifyPublishedBoard() = runBlocking {
        val published = CustomBoard.restore(
            id = "published-board-1",
            name = "Published Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells,
            status = BoardStatus.PUBLISHED
        )

        database.customBoardDao().insert(
            CustomBoardMapper.toEntity(
                published,
                1000L,
                1000L
            )
        )

        val replacement = CustomBoard.restore(
            id = published.id,
            name = "Changed Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(4).cells,
            status = BoardStatus.DRAFT
        )

        assertFalse(
            repository.updateDraft(replacement)
        )

        assertFalse(
            repository.deleteDraft(published.id)
        )

        val restored = requireNotNull(
            repository.findById(published.id)
        )

        assertBoardsEqual(published, restored)
    }

    @Test
    fun shouldObserveBoardListChanges() = runBlocking {
        val board = createDraft()

        val initialEmission = CompletableDeferred<Unit>()

        val collection = async {
            withTimeout(5000L) {
                repository.boards
                    .onEach { boards ->
                        if (boards.isEmpty()) {
                            initialEmission.complete(Unit)
                        }
                    }
                    .take(2)
                    .toList()
            }
        }

        withTimeout(5000L) {
            initialEmission.await()
        }

        repository.createDraft(board)

        val emissions = collection.await()

        assertEquals(2, emissions.size)
        assertTrue(emissions.first().isEmpty())
        assertEquals(1, emissions.last().size)

        assertBoardsEqual(
            board,
            emissions.last().first()
        )
    }

    @Test
    fun shouldPersistDraftAfterDatabaseReopening() =
        runBlocking {

            val context = InstrumentationRegistry
                .getInstrumentation()
                .targetContext

            val databaseName =
                "board_test_${UUID.randomUUID()}.db"

            val original = CustomBoard.createDraft(
                name = "Persistent Honeycomb",
                gridType = GridType.HEXAGONAL,
                cells = BoardFactory.hexagonal(2).cells -
                        CellPosition(0, 0)
            )

            fun openDatabase(): GameDatabase {
                return Room.databaseBuilder(
                    context,
                    GameDatabase::class.java,
                    databaseName
                ).build()
            }

            try {
                val firstDatabase = openDatabase()

                try {
                    val firstRepository =
                        RoomBoardRepository(
                            database = firstDatabase
                        )

                    firstRepository.createDraft(
                        original
                    )
                } finally {
                    firstDatabase.close()
                }

                val secondDatabase = openDatabase()

                try {
                    val secondRepository =
                        RoomBoardRepository(
                            database = secondDatabase
                        )

                    val restored = requireNotNull(
                        secondRepository.findById(
                            original.id
                        )
                    )

                    assertBoardsEqual(
                        original,
                        restored
                    )

                    assertEquals(
                        1,
                        secondRepository.boards
                            .first().size
                    )
                } finally {
                    secondDatabase.close()
                }

            } finally {
                context.deleteDatabase(databaseName)
            }

            Unit
        }

    private fun createDraft(
        name: String = "Square Ring"
    ): CustomBoard {

        return CustomBoard.createDraft(
            name = name,
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells -
                    CellPosition(1, 1)
        )
    }

    private fun assertBoardsEqual(
        expected: CustomBoard,
        actual: CustomBoard
    ) {
        assertEquals(expected.id, actual.id)
        assertEquals(expected.title, actual.title)
        assertEquals(expected.status, actual.status)
        assertEquals(expected.gridType, actual.gridType)
        assertEquals(expected.cellCount, actual.cellCount)

        assertEquals(
            expected.definition.cells,
            actual.definition.cells
        )
    }
}