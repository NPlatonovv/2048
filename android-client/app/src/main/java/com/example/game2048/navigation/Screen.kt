package com.example.game2048.navigation

enum class Screen(val route: String) {
	MAIN_MENU("main_menu"),
	SELECT_BOARD("select_board"),
	GAME("game"),
	BOARDS("boards"),
	BOARD_EDITOR("board_editor"),
	EDIT_BOARD("edit_board/{boardId}"),
	SETTINGS("settings"),
    LEADERBOARD("leaderboard?boardId={boardId}")
}