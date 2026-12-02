package com.example.game2048.ui.boards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game2048.data.board.InMemoryBoardRepository
import com.example.game2048.domain.board.BoardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class BoardsViewModel(
    internal val repository: BoardRepository =
        InMemoryBoardRepository()
) : ViewModel() {

    private val selectedTab = MutableStateFlow(
        BoardsTab.MY_BOARDS
    )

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
}