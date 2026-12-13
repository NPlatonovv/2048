package com.example.game2048.domain.game

import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.core.ReplayTrace
import com.example.game2048.domain.board.BoardSnapshot

data class SavedGame(
    val board: BoardSnapshot,
    val currentState: GameState,
    val previousState: GameState? = null,
    val replay: ReplayTrace? = null
) {
    init {
        require(
            currentState.status == GameStatus.ACTIVE ||
                    currentState.status == GameStatus.VICTORY
        ) {
            "Only unfinished games can be saved"
        }

        require(
            currentState.board.gridType == board.gridType &&
                    currentState.board.cells == board.definition.cells
        ) {
            "Current game state does not match the board"
        }

        if (previousState != null) {
            require(
                previousState.board.gridType == board.gridType &&
                        previousState.board.cells ==
                        board.definition.cells
            ) {
                "Previous game state does not match the board"
            }
        }

        GameEngine().restoreGame(
            currentState,
            previousState
        )
    }
}