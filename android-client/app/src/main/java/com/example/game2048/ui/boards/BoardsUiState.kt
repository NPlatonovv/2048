package com.example.game2048.ui.boards

import com.example.game2048.domain.board.CustomBoard

data class BoardsUiState(
    val selectedTab: BoardsTab = BoardsTab.MY_BOARDS,
    val myBoards: List<CustomBoard> = emptyList(),
    val browseBoards: List<CustomBoard> = emptyList(),
    val downloadedBoards: List<CustomBoard> = emptyList(),
    val catalogOwners: Map<String, String> = emptyMap(),
    val onlineAvailable: Boolean = false,
    val canManageOnline: Boolean = false,
    val myBusy: Boolean = false,
    val browseBusy: Boolean = false,
    val actionBusy: Boolean = false,
    val onlineMessage: String? = null,
    val search: String = "",
    val hasMore: Boolean = false,
    val catalogLoaded: Boolean = false
) {
    val playableCustomBoards: List<CustomBoard>
        get() = (myBoards + downloadedBoards).distinctBy { it.id }
}
