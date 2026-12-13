package com.example.game2048.ui.game

import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.core.ReplayTrace
import com.example.game2048.domain.board.PlayableBoard
import com.example.game2048.ui.game.animation.MoveAnimation

data class GameUiState(
    val board: PlayableBoard? = null,
    val gameState: GameState? = null,
    val canUndo: Boolean = false,
    val errorMessage: String? = null,
    val bestScore: Long = 0L,
    val isPaused: Boolean = false,
    val animation: MoveAnimation? = null,
    val replay: ReplayTrace? = null
) {
    val canContinue: Boolean
        get() = status == GameStatus.ACTIVE ||
                status == GameStatus.VICTORY

    val score: Long
        get() = gameState?.score ?: 0L

    val status: GameStatus?
        get() = gameState?.status

    val isAnimating: Boolean
        get() = animation != null

    val canMove: Boolean
        get() = status == GameStatus.ACTIVE &&
                !isPaused &&
                !isAnimating &&
                errorMessage == null
}