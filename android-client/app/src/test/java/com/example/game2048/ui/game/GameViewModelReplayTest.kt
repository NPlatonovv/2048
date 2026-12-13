package com.example.game2048.ui.game

import com.example.game2048.core.ReplayTrace
import com.example.game2048.domain.board.StandardBoard
import org.junit.Assert.*
import org.junit.Test

class GameViewModelReplayTest {
    @Test fun recordsOnlyAcceptedActionsAndUndo() {
        val model = GameViewModel(recordReplays = true)
        val board = StandardBoard.SQUARE_4
        model.startNewGame(board)
        val initial = requireNotNull(model.uiState.value.replay)
        assertEquals("", initial.actions())
        for (direction in board.gridType.directions) {
            model.move(direction)
            if (model.uiState.value.isAnimating) break
        }
        val moved = model.uiState.value
        assertNotNull(moved.animation)
        val trace = requireNotNull(moved.replay)
        assertEquals(1, trace.actions().length)
        assertTrue(ReplayTrace.sameState(moved.gameState, trace.reconstruct(board.definition).state))
        model.completeAnimation(requireNotNull(moved.animation))
        model.undo()
        val undone = model.uiState.value
        val undoTrace = requireNotNull(undone.replay)
        assertEquals(2, undoTrace.actions().length)
        assertEquals(ReplayTrace.UNDO, undoTrace.actions().last())
        assertTrue(ReplayTrace.sameState(undone.gameState, undoTrace.reconstruct(board.definition).state))
    }
}
