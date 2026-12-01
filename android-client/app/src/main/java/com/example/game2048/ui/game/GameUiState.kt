package com.example.game2048.ui.game

import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.domain.board.StandardBoard

data class GameUiState(
    val board: StandardBoard? = null,
    val gameState: GameState? = null,
    val canUndo: Boolean = false,
    val errorMessage: String? = null,
    val bestScore: Long = 0L,
    val isPaused: Boolean = false
) {
    val canContinue: Boolean
        get() = gameState?.status == GameStatus.ACTIVE ||
                gameState?.status == GameStatus.VICTORY

    val score: Long
        get() = gameState?.score ?: 0L

    val status: GameStatus?
        get() = gameState?.status

    val canMove: Boolean
        get() = status == GameStatus.ACTIVE &&
                !isPaused &&
                errorMessage == null
}