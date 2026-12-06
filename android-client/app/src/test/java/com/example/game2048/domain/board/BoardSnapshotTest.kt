package com.example.game2048.domain.board

import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import org.junit.Assert.*
import org.junit.Test

class BoardSnapshotTest {

    @Test
    fun shouldCreateSnapshotOfStandardBoard() {
        val board = StandardBoard.SQUARE_4

        val snapshot = BoardSnapshot.from(board)

        assertEquals(board.id, snapshot.id)
        assertEquals(board.title, snapshot.title)
        assertEquals(board.gridType, snapshot.gridType)
        assertEquals(16, snapshot.cellCount)

        assertEquals(
            board.definition.cells,
            snapshot.definition.cells
        )
    }

    @Test
    fun shouldCreateSnapshotOfCustomBoard() {
        val board = createCustomBoard()

        val snapshot = BoardSnapshot.from(board)

        assertEquals(board.id, snapshot.id)
        assertEquals(board.title, snapshot.title)
        assertEquals(8, snapshot.cellCount)

        assertEquals(
            board.definition.cells,
            snapshot.definition.cells
        )
    }

    @Test
    fun shouldPreserveOriginalSnapshotAfterBoardEditing() {
        val original = createCustomBoard()

        val snapshot = BoardSnapshot.from(original)

        val edited = original.edit(
            name = "Updated Board",
            gridType = GridType.HEXAGONAL,
            cells = BoardFactory.hexagonal(2).cells
        )

        assertEquals(snapshot.id, edited.id)
        assertEquals("Square Ring", snapshot.title)
        assertEquals(GridType.SQUARE, snapshot.gridType)
        assertEquals(8, snapshot.cellCount)

        assertEquals(19, edited.cellCount)
    }

    @Test
    fun shouldPreserveBoardRecordKey() {
        val board = createCustomBoard()

        val snapshot = BoardSnapshot.from(board)

        assertEquals(
            BoardRecordKey.from(board),
            BoardRecordKey.from(snapshot)
        )
    }

    @Test
    fun shouldRejectBlankIdentifier() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            BoardSnapshot(
                id = "",
                title = "My Board",
                definition = BoardFactory.square(3)
            )
        }
    }

    private fun createCustomBoard(): CustomBoard {

        return CustomBoard.createDraft(
            name = "Square Ring",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells -
                    CellPosition(1, 1)
        )
    }
}