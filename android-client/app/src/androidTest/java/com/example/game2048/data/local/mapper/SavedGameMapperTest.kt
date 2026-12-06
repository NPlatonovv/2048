package com.example.game2048.data.local.mapper

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardSnapshot
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.game.SavedGame
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SavedGameMapperTest {

    @Test
    fun shouldConvertSavedGameToEntity() {
        val game = createGame()

        val entity = SavedGameMapper.toEntity(
            game = game,
            updatedAt = 5000L
        )

        assertEquals(1, entity.id)
        assertEquals(game.board.id, entity.boardId)
        assertEquals(5000L, entity.updatedAt)

        assertTrue(
            entity.boardSnapshotJson.isNotBlank()
        )

        assertTrue(
            entity.currentStateJson.isNotBlank()
        )

        assertNotNull(
            entity.previousStateJson
        )
    }

    @Test
    fun shouldRestoreCompleteSavedGame() {
        val original = createGame()

        val restored = SavedGameMapper.toDomain(
            SavedGameMapper.toEntity(
                original,
                5000L
            )
        )

        assertEquals(
            original.board.id,
            restored.board.id
        )

        assertEquals(
            original.board.title,
            restored.board.title
        )

        assertEquals(
            original.board.definition.cells,
            restored.board.definition.cells
        )

        assertStatesEqual(
            original.currentState,
            restored.currentState
        )

        assertStatesEqual(
            original.previousState!!,
            restored.previousState!!
        )

        assertSame(
            restored.board.definition,
            restored.currentState.board
        )

        assertSame(
            restored.board.definition,
            restored.previousState!!.board
        )
    }

    @Test
    fun shouldRestoreSavedGameWithoutUndo() {
        val original = createGame().copy(
            previousState = null
        )

        val entity = SavedGameMapper.toEntity(
            original,
            5000L
        )

        assertNull(entity.previousStateJson)

        val restored =
            SavedGameMapper.toDomain(entity)

        assertNull(restored.previousState)

        assertStatesEqual(
            original.currentState,
            restored.currentState
        )
    }

    @Test
    fun shouldRejectMismatchedBoardIdentifier() {
        val entity = SavedGameMapper.toEntity(
            createGame(),
            5000L
        ).copy(
            boardId = "different-board"
        )

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            SavedGameMapper.toDomain(entity)
        }
    }

    private fun createGame(): SavedGame {

        val customBoard = CustomBoard.createDraft(
            name = "Square Ring",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells -
                    CellPosition(1, 1)
        )

        val board =
            BoardSnapshot.from(customBoard)

        val previous = GameState(
            board.definition,
            mapOf(
                CellPosition(0, 0) to 2L,
                CellPosition(2, 0) to 2L
            ),
            0L,
            false,
            GameStatus.ACTIVE
        )

        val current = GameState(
            board.definition,
            mapOf(
                CellPosition(0, 0) to 4L,
                CellPosition(2, 2) to 2L
            ),
            4L,
            false,
            GameStatus.ACTIVE
        )

        return SavedGame(
            board = board,
            currentState = current,
            previousState = previous
        )
    }

    private fun assertStatesEqual(
        expected: GameState,
        actual: GameState
    ) {
        assertEquals(expected.score, actual.score)
        assertEquals(expected.tiles, actual.tiles)
        assertEquals(expected.status, actual.status)

        assertEquals(
            expected.isVictoryAchieved,
            actual.isVictoryAchieved
        )

        assertEquals(
            expected.board.cells,
            actual.board.cells
        )
    }
}