package com.example.game2048.ui.boards

import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.GridType
import com.example.game2048.data.board.InMemoryBoardRepository
import com.example.game2048.domain.board.CustomBoard
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BoardsViewModelTest {

    private lateinit var repository: InMemoryBoardRepository
    private lateinit var viewModel: BoardsViewModel

    @Before
    fun setUp() {
        repository = InMemoryBoardRepository()

        InstrumentationRegistry
            .getInstrumentation()
            .runOnMainSync {
                viewModel = BoardsViewModel(repository)
            }
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun shouldHaveDefaultUiState() {
        val state = viewModel.uiState.value

        assertEquals(
            BoardsTab.MY_BOARDS,
            state.selectedTab
        )

        assertTrue(state.myBoards.isEmpty())
        assertTrue(state.browseBoards.isEmpty())
    }

    @Test
    fun shouldSelectBrowseBoardsTab() = runBlocking {
        viewModel.selectTab(
            BoardsTab.BROWSE_BOARDS
        )

        val state = withTimeout(5000L) {
            viewModel.uiState.first {
                it.selectedTab == BoardsTab.BROWSE_BOARDS
            }
        }

        assertEquals(
            BoardsTab.BROWSE_BOARDS,
            state.selectedTab
        )
    }

    @Test
    fun shouldReturnToMyBoardsTab() = runBlocking {
        viewModel.selectTab(
            BoardsTab.BROWSE_BOARDS
        )

        withTimeout(5000L) {
            viewModel.uiState.first {
                it.selectedTab == BoardsTab.BROWSE_BOARDS
            }
        }

        viewModel.selectTab(
            BoardsTab.MY_BOARDS
        )

        val state = withTimeout(5000L) {
            viewModel.uiState.first {
                it.selectedTab == BoardsTab.MY_BOARDS
            }
        }

        assertEquals(
            BoardsTab.MY_BOARDS,
            state.selectedTab
        )
    }

    @Test
    fun shouldObserveNewDrafts() = runBlocking {
        val board = createDraft()

        repository.saveDraft(board)

        val state = withTimeout(5000L) {
            viewModel.uiState.first {
                it.myBoards.any { item ->
                    item.id == board.id
                }
            }
        }

        assertEquals(1, state.myBoards.size)
        assertSame(board, state.myBoards.first())
    }

    @Test
    fun shouldObserveUpdatedDrafts() = runBlocking {
        val original = createDraft()

        repository.saveDraft(original)

        val updated = original.edit(
            name = "Updated Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(4).cells
        )

        repository.saveDraft(updated)

        val state = withTimeout(5000L) {
            viewModel.uiState.first {
                it.myBoards.any { item ->
                    item.id == original.id &&
                            item.title == "Updated Board"
                }
            }
        }

        assertEquals(1, state.myBoards.size)
        assertSame(updated, state.myBoards.first())
    }

    @Test
    fun shouldObserveDraftDeletion() = runBlocking {
        val board = createDraft()

        repository.saveDraft(board)

        withTimeout(5000L) {
            viewModel.uiState.first {
                it.myBoards.isNotEmpty()
            }
        }

        repository.deleteDraft(board.id)

        val state = withTimeout(5000L) {
            viewModel.uiState.first {
                it.myBoards.isEmpty()
            }
        }

        assertTrue(state.myBoards.isEmpty())
    }

    @Test
    fun shouldPreserveBoardsWhenChangingTab() =
        runBlocking {

            val board = createDraft()

            repository.saveDraft(board)

            viewModel.selectTab(
                BoardsTab.BROWSE_BOARDS
            )

            val state = withTimeout(5000L) {
                viewModel.uiState.first {
                    it.selectedTab ==
                            BoardsTab.BROWSE_BOARDS &&
                            it.myBoards.isNotEmpty()
                }
            }

            assertEquals(1, state.myBoards.size)
            assertSame(board, state.myBoards.first())
            assertTrue(state.browseBoards.isEmpty())
        }

    @Test
    fun shouldRequestDraftDeletion() = runBlocking {
        val board = createDraft()

        repository.saveDraft(board)

        viewModel.requestDelete(board)

        val state = viewModel.deletionState.value

        assertSame(board, state.pendingBoard)
        assertFalse(state.isDeleting)
        assertEquals(1, repository.boards.first().size)
    }

    @Test
    fun shouldCancelDraftDeletion() = runBlocking {
        val board = createDraft()

        repository.saveDraft(board)

        viewModel.requestDelete(board)
        viewModel.cancelDelete()

        val state = viewModel.deletionState.value

        assertNull(state.pendingBoard)
        assertFalse(state.isDeleting)
        assertSame(board, repository.findById(board.id))
    }

    @Test
    fun shouldDeleteDraftAfterConfirmation() = runBlocking {
        val board = createDraft()

        repository.saveDraft(board)

        viewModel.requestDelete(board)
        viewModel.confirmDelete()

        withTimeout(5000L) {
            repository.boards.first {
                it.isEmpty()
            }
        }

        val state = withTimeout(5000L) {
            viewModel.deletionState.first {
                !it.isDeleting &&
                        it.pendingBoard == null
            }
        }

        assertNull(repository.findById(board.id))
        assertNull(state.errorMessage)
    }

    @Test
    fun shouldNotDeleteWithoutConfirmation() = runBlocking {
        val board = createDraft()

        repository.saveDraft(board)

        viewModel.confirmDelete()

        assertSame(
            board,
            repository.findById(board.id)
        )

        assertNull(
            viewModel.deletionState.value.pendingBoard
        )
    }

    @Test
    fun shouldReportDeletionFailureForMissingBoard() =
        runBlocking {
            val board = createDraft()

            viewModel.requestDelete(board)
            viewModel.confirmDelete()

            val state = withTimeout(5000L) {
                viewModel.deletionState.first {
                    it.errorMessage != null
                }
            }

            assertFalse(state.isDeleting)
            assertNull(state.pendingBoard)

            assertEquals(
                "Board could not be deleted.",
                state.errorMessage
            )

            viewModel.dismissDeletionError()

            assertNull(
                viewModel.deletionState.value.errorMessage
            )
        }

    private fun createDraft(): CustomBoard {
        return CustomBoard.createDraft(
            name = "My Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )
    }
}