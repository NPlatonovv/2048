package com.example.game2048.ui.boards

import com.example.game2048.domain.board.CustomBoard

data class BoardsUiState(
    val selectedTab: BoardsTab = BoardsTab.MY_BOARDS,
    val myBoards: List<CustomBoard> = emptyList(),
    val browseBoards: List<CustomBoard> = emptyList()
)