package com.example.game2048.domain.board

import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import org.junit.Assert.*
import org.junit.Test

class BoardRecordKeyTest {

    @Test
    fun shouldCreateEqualKeysForSameBoard() {
        val board = StandardBoard.SQUARE_4

        val first = BoardRecordKey.from(board)
        val second = BoardRecordKey.from(board)

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    fun shouldDistinguishDifferentStandardBoards() {
        val first = BoardRecordKey.from(
            StandardBoard.SQUARE_3
        )

        val second = BoardRecordKey.from(
            StandardBoard.SQUARE_4
        )

        assertNotEquals(first, second)
    }

    @Test
    fun shouldPreserveKeyAfterRenamingBoard() {
        val original = createDraft()

        val renamed = original.edit(
            name = "Renamed Board",
            gridType = original.gridType,
            cells = original.definition.cells
        )

        assertEquals(
            BoardRecordKey.from(original),
            BoardRecordKey.from(renamed)
        )
    }

    @Test
    fun shouldChangeKeyAfterChangingCellCount() {
        val original = createDraft()

        val edited = original.edit(
            name = original.title,
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(4).cells
        )

        assertEquals(original.id, edited.id)

        assertNotEquals(
            BoardRecordKey.from(original),
            BoardRecordKey.from(edited)
        )
    }

    @Test
    fun shouldChangeKeyAfterChangingCellPositions() {
        val original = createDraft()

        val cells = original.definition.cells -
                CellPosition(2, 2) +
                CellPosition(3, 1)

        val edited = original.edit(
            name = original.title,
            gridType = original.gridType,
            cells = cells
        )

        assertEquals(
            original.cellCount,
            edited.cellCount
        )

        assertNotEquals(
            BoardRecordKey.from(original),
            BoardRecordKey.from(edited)
        )
    }

    @Test
    fun shouldChangeKeyAfterChangingGridType() {
        val original = createDraft()

        val edited = original.edit(
            name = original.title,
            gridType = GridType.HEXAGONAL,
            cells = original.definition.cells
        )

        assertEquals(
            original.definition.cells,
            edited.definition.cells
        )

        assertNotEquals(
            BoardRecordKey.from(original),
            BoardRecordKey.from(edited)
        )
    }

    @Test
    fun shouldDistinguishIdenticalBoardsWithDifferentIds() {
        val first = createDraft()
        val second = createDraft()

        assertEquals(
            first.definition.cells,
            second.definition.cells
        )

        assertNotEquals(
            BoardRecordKey.from(first),
            BoardRecordKey.from(second)
        )
    }

    @Test
    fun shouldIgnoreCellIterationOrder() {
        val original = createDraft()

        val reordered = original.edit(
            name = original.title,
            gridType = original.gridType,
            cells = original.definition.cells
                .toList()
                .reversed()
                .toSet()
        )

        val first = BoardRecordKey.from(original)
        val second = BoardRecordKey.from(reordered)

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    fun shouldRestoreOriginalKeyAfterRevertingGeometry() {
        val original = createDraft()

        val edited = original.edit(
            name = "Edited Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(4).cells
        )

        val restored = edited.edit(
            name = original.title,
            gridType = original.gridType,
            cells = original.definition.cells
        )

        assertEquals(
            BoardRecordKey.from(original),
            BoardRecordKey.from(restored)
        )
    }

    private fun createDraft(): CustomBoard {
        return CustomBoard.createDraft(
            name = "My Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )
    }
}