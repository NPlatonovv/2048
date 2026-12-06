package com.example.game2048.data.board

import com.example.game2048.core.BoardFactory
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.CustomBoard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class InMemoryBoardRepositoryTest {

    private lateinit var repository: InMemoryBoardRepository

    @Before
    fun setUp() {
        repository = InMemoryBoardRepository()
    }

    @Test
    fun shouldHaveEmptyInitialBoardList() = runBlocking {
        assertTrue(
            repository.boards.first().isEmpty()
        )
    }

    @Test
    fun shouldSaveNewDraft() = runBlocking {
        val board = createDraft()

        repository.saveDraft(board)

        val boards = repository.boards.first()

        assertEquals(1, boards.size)
        assertSame(board, boards.first())
    }

    @Test
    fun shouldFindBoardById() = runBlocking {
        val board = createDraft()

        repository.saveDraft(board)

        val found = repository.findById(board.id)

        assertSame(board, found)
    }

    @Test
    fun shouldReturnNullForUnknownBoard() = runBlocking {
        assertNull(
            repository.findById("unknown-id")
        )
    }

    @Test
    fun shouldUpdateExistingDraft() = runBlocking {
        val original = createDraft()

        repository.saveDraft(original)

        val updated = original.edit(
            name = "Updated Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(4).cells
        )

        repository.saveDraft(updated)

        val boards = repository.boards.first()

        assertEquals(1, boards.size)

        assertEquals(
            original.id,
            boards.first().id
        )

        assertEquals(
            "Updated Board",
            boards.first().title
        )

        assertEquals(
            16,
            boards.first().cellCount
        )
    }

    @Test
    fun shouldStoreMultipleDrafts() = runBlocking {
        val first = createDraft("First Board")
        val second = createDraft("Second Board")

        repository.saveDraft(first)
        repository.saveDraft(second)

        val boards = repository.boards.first()

        assertEquals(2, boards.size)

        assertTrue(
            boards.any { it.id == first.id }
        )

        assertTrue(
            boards.any { it.id == second.id }
        )
    }

    @Test
    fun shouldAllowDuplicateBoardNames() = runBlocking {
        val first = createDraft("My Board")
        val second = createDraft("My Board")

        repository.saveDraft(first)
        repository.saveDraft(second)

        val boards = repository.boards.first()

        assertEquals(2, boards.size)
        assertNotEquals(first.id, second.id)
    }

    @Test
    fun shouldDeleteExistingDraft() = runBlocking {
        val board = createDraft()

        repository.saveDraft(board)

        assertTrue(
            repository.deleteDraft(board.id)
        )

        assertTrue(
            repository.boards.first().isEmpty()
        )

        assertNull(
            repository.findById(board.id)
        )
    }

    @Test
    fun shouldReturnFalseWhenDeletingUnknownBoard() =
        runBlocking {

            assertFalse(
                repository.deleteDraft("unknown-id")
            )
        }

    @Test
    fun shouldPreserveOtherDraftsAfterDeletion() =
        runBlocking {

            val first = createDraft("First Board")
            val second = createDraft("Second Board")

            repository.saveDraft(first)
            repository.saveDraft(second)

            repository.deleteDraft(first.id)

            val boards = repository.boards.first()

            assertEquals(1, boards.size)
            assertSame(second, boards.first())
        }

    @Test
    fun shouldNotDuplicateBoardWhenSavedTwice() =
        runBlocking {

            val board = createDraft()

            repository.saveDraft(board)
            repository.saveDraft(board)

            assertEquals(
                1,
                repository.boards.first().size
            )
        }

    @Test
    fun shouldPreserveDraftInsertionOrder() = runBlocking {
        val first = createDraft("First Board")
        val second = createDraft("Second Board")

        repository.saveDraft(first)
        repository.saveDraft(second)

        val updated = first.edit(
            name = "Updated First Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(4).cells
        )

        repository.saveDraft(updated)

        val boards = repository.boards.first()

        assertEquals(
            listOf(first.id, second.id),
            boards.map { it.id }
        )
    }

    @Test
    fun shouldHandleConcurrentDraftSaving() = runBlocking {
        val boards = (1..20).map {
            createDraft("Board $it")
        }

        val jobs = boards.map { board ->
            launch(kotlinx.coroutines.Dispatchers.Default) {
                repository.saveDraft(board)
            }
        }

        jobs.forEach {
            it.join()
        }

        val savedBoards = repository.boards.first()

        assertEquals(20, savedBoards.size)

        assertEquals(
            boards.map { it.id }.toSet(),
            savedBoards.map { it.id }.toSet()
        )
    }

    @Test
    fun shouldCreateDraftExplicitly() = runBlocking {
        val board = createDraft()

        repository.createDraft(board)

        assertEquals(
            board.id,
            repository.findById(board.id)?.id
        )
    }

    @Test
    fun shouldUpdateExistingDraftExplicitly() = runBlocking {
        val original = createDraft()

        repository.createDraft(original)

        val updated = original.edit(
            name = "Updated Board",
            gridType = original.gridType,
            cells = original.definition.cells
        )

        assertTrue(
            repository.updateDraft(updated)
        )

        assertEquals(
            "Updated Board",
            repository.findById(original.id)?.title
        )

        assertEquals(
            1,
            repository.boards.first().size
        )
    }

    @Test
    fun shouldNotRecreateDeletedDraftDuringUpdate() =
        runBlocking {

            val board = createDraft()

            repository.createDraft(board)
            repository.deleteDraft(board.id)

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

    private fun createDraft(
        name: String = "My Board"
    ): CustomBoard {
        return CustomBoard.createDraft(
            name = name,
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )
    }
}