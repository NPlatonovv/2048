package com.example.game2048.ui.boards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game2048.data.board.InMemoryBoardRepository
import com.example.game2048.domain.board.BoardRepository
import com.example.game2048.domain.board.CustomBoard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BoardDeletionState(
    val pendingBoard: CustomBoard? = null,
    val isDeleting: Boolean = false,
    val errorMessage: String? = null
)

class BoardsViewModel(
    internal val repository: BoardRepository =
        InMemoryBoardRepository()
) : ViewModel() {

    private val selectedTab = MutableStateFlow(
        BoardsTab.MY_BOARDS
    )

    private val _deletionState = MutableStateFlow(
        BoardDeletionState()
    )

    val deletionState: StateFlow<BoardDeletionState> =
        _deletionState.asStateFlow()

    val uiState: StateFlow<BoardsUiState> =
        combine(
            selectedTab,
            repository.boards
        ) { tab, boards ->

            BoardsUiState(
                selectedTab = tab,
                myBoards = boards
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = BoardsUiState()
        )

    fun selectTab(tab: BoardsTab) {
        selectedTab.value = tab
    }

    fun requestDelete(board: CustomBoard) {
        _deletionState.update { state ->
            if (
                state.isDeleting ||
                state.pendingBoard != null ||
                !board.isEditable
            ) {
                state
            } else {
                BoardDeletionState(
                    pendingBoard = board
                )
            }
        }
    }

    fun cancelDelete() {
        _deletionState.update { state ->
            if (state.isDeleting) {
                state
            } else {
                BoardDeletionState()
            }
        }
    }

    fun confirmDelete() {
        val state = _deletionState.value

        val board = state.pendingBoard ?: return

        if (state.isDeleting) {
            return
        }

        _deletionState.value = state.copy(
            isDeleting = true,
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                val deleted = repository.deleteDraft(
                    board.id
                )

                _deletionState.value = if (deleted) {
                    BoardDeletionState()
                } else {
                    BoardDeletionState(
                        errorMessage =
                            "Board could not be deleted."
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _deletionState.value =
                    BoardDeletionState(
                        errorMessage =
                            "Unable to delete board. Please try again."
                    )
            }
        }
    }

    fun dismissDeletionError() {
        _deletionState.update {
            it.copy(errorMessage = null)
        }
    }
}