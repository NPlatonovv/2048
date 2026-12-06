package com.example.game2048.domain.game

import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.domain.board.BoardSnapshot
import com.example.game2048.domain.board.StandardBoard
import org.junit.Assert.*
import org.junit.Test

class SavedGameTest {

    private val board = BoardSnapshot.from(
        StandardBoard.SQUARE_4
    )

    @Test
    fun shouldCreateSavedGameWithoutUndo() {
        val state = createActiveState()

        val game = SavedGame(
            board = board,
            currentState = state
        )

        assertSame(state, game.currentState)
        assertNull(game.previousState)
    }

    @Test
    fun shouldCreateSavedGameWithUndo() {
        val previous = GameState(
            board.definition,
            mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            ),
            0L,
            false,
            GameStatus.ACTIVE
        )

        val current = createActiveState(
            score = 4L
        )

        val game = SavedGame(
            board = board,
            currentState = current,
            previousState = previous
        )

        assertSame(current, game.currentState)
        assertSame(previous, game.previousState)
    }

    @Test
    fun shouldAllowVictoryState() {
        val state = GameState(
            board.definition,
            mapOf(
                CellPosition(0, 0) to 2048L,
                CellPosition(1, 0) to 2L
            ),
            2048L,
            true,
            GameStatus.VICTORY
        )

        val game = SavedGame(
            board = board,
            currentState = state
        )

        assertEquals(
            GameStatus.VICTORY,
            game.currentState.status
        )
    }

    @Test
    fun shouldRejectGameOverState() {
        val tiles = board.definition.cells
            .associateWith { position ->
                if (
                    (position.x() + position.y()) % 2 == 0
                ) {
                    2L
                } else {
                    4L
                }
            }

        val state = GameState(
            board.definition,
            tiles,
            0L,
            false,
            GameStatus.GAME_OVER
        )

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            SavedGame(
                board = board,
                currentState = state
            )
        }
    }

    @Test
    fun shouldRejectFinishedGame() {
        val state = GameState(
            board.definition,
            mapOf(
                CellPosition(0, 0) to 2048L
            ),
            2048L,
            true,
            GameStatus.FINISHED
        )

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            SavedGame(
                board = board,
                currentState = state
            )
        }
    }

    @Test
    fun shouldRejectDifferentCurrentStateGeometry() {
        val state = GameState(
            BoardFactory.square(3),
            mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            ),
            0L,
            false,
            GameStatus.ACTIVE
        )

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            SavedGame(
                board = board,
                currentState = state
            )
        }
    }

    @Test
    fun shouldRejectDifferentPreviousStateGeometry() {
        val previous = GameState(
            BoardFactory.square(3),
            mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(1, 0) to 2L
            ),
            0L,
            false,
            GameStatus.ACTIVE
        )

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            SavedGame(
                board = board,
                currentState = createActiveState(),
                previousState = previous
            )
        }
    }

    private fun createActiveState(
        score: Long = 4L
    ): GameState {

        return GameState(
            board.definition,
            mapOf(
                CellPosition(0, 0) to 4L,
                CellPosition(3, 3) to 2L
            ),
            score,
            false,
            GameStatus.ACTIVE
        )
    }
}