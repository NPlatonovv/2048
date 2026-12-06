package com.example.game2048.domain.board

import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameStatus
import com.example.game2048.core.GridType
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class CustomBoardTest {

    @Test
    fun shouldCreateSquareDraft() {
        val board = CustomBoard.createDraft(
            name = "My Square Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )

        assertEquals("My Square Board", board.title)
        assertEquals(BoardStatus.DRAFT, board.status)
        assertEquals(GridType.SQUARE, board.gridType)
        assertEquals(9, board.cellCount)

        assertTrue(board.isEditable)
    }

    @Test
    fun shouldCreateHexagonalDraft() {
        val board = CustomBoard.createDraft(
            name = "My Hexagonal Board",
            gridType = GridType.HEXAGONAL,
            cells = BoardFactory.hexagonal(2).cells
        )

        assertEquals(BoardStatus.DRAFT, board.status)
        assertEquals(GridType.HEXAGONAL, board.gridType)
        assertEquals(19, board.cellCount)

        assertTrue(board.isEditable)
    }

    @Test
    fun shouldGenerateValidUuid() {
        val board = createDefaultBoard()

        val uuid = UUID.fromString(board.id)

        assertEquals(
            uuid.toString(),
            board.id
        )
    }

    @Test
    fun shouldGenerateUniqueIdentifiers() {
        val first = createDefaultBoard()
        val second = createDefaultBoard()

        assertNotEquals(
            first.id,
            second.id
        )
    }

    @Test
    fun shouldTrimBoardName() {
        val board = CustomBoard.createDraft(
            name = "   My Board   ",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )

        assertEquals(
            "My Board",
            board.title
        )
    }

    @Test
    fun shouldRejectInvalidDraft() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            CustomBoard.createDraft(
                name = "",
                gridType = GridType.SQUARE,
                cells = emptySet()
            )
        }
    }

    @Test
    fun shouldEditDraftAndPreserveIdentifier() {
        val original = createDefaultBoard()

        val edited = original.edit(
            name = "Updated Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(4).cells
        )

        assertEquals(original.id, edited.id)
        assertEquals("Updated Board", edited.title)
        assertEquals(16, edited.cellCount)
        assertEquals(BoardStatus.DRAFT, edited.status)

        assertNotSame(original, edited)
    }

    @Test
    fun shouldPreserveOriginalBoardAfterEditing() {
        val original = createDefaultBoard()

        original.edit(
            name = "Updated Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(4).cells
        )

        assertEquals("My Board", original.title)
        assertEquals(9, original.cellCount)
        assertEquals(GridType.SQUARE, original.gridType)
    }

    @Test
    fun shouldAllowChangingDraftGridType() {
        val original = createDefaultBoard()

        val edited = original.edit(
            name = "Hexagonal Board",
            gridType = GridType.HEXAGONAL,
            cells = BoardFactory.hexagonal(1).cells
        )

        assertEquals(original.id, edited.id)
        assertEquals(GridType.HEXAGONAL, edited.gridType)
        assertEquals(7, edited.cellCount)
    }

    @Test
    fun shouldRejectInvalidDraftEditing() {
        val original = createDefaultBoard()

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            original.edit(
                name = "",
                gridType = GridType.SQUARE,
                cells = emptySet()
            )
        }

        assertEquals("My Board", original.title)
        assertEquals(9, original.cellCount)
    }

    @Test
    fun shouldProtectBoardFromExternalCellChanges() {
        val cells = BoardFactory.square(3)
            .cells.toMutableSet()

        val board = CustomBoard.createDraft(
            name = "Immutable Board",
            gridType = GridType.SQUARE,
            cells = cells
        )

        cells.clear()

        assertEquals(9, board.cellCount)

        assertTrue(
            board.definition.contains(
                CellPosition(0, 0)
            )
        )
    }

    @Test
    fun shouldSupportCustomBoardWithGameEngine() {
        val cells = BoardFactory.square(3).cells -
                CellPosition(1, 1)

        val board = CustomBoard.createDraft(
            name = "Square Ring",
            gridType = GridType.SQUARE,
            cells = cells
        )

        val engine = GameEngine()

        val state = engine.startNewGame(
            board.definition
        )

        assertEquals(8, state.board.cellCount)
        assertEquals(2, state.occupiedCellCount)
        assertEquals(GameStatus.ACTIVE, state.status)

        assertFalse(
            state.board.contains(
                CellPosition(1, 1)
            )
        )
    }

    @Test
    fun shouldPreserveGameBoardAfterDraftEditing() {
        val original = createDefaultBoard()

        val engine = GameEngine()

        engine.startNewGame(
            original.definition
        )

        val edited = original.edit(
            name = "Updated Board",
            gridType = GridType.HEXAGONAL,
            cells = BoardFactory.hexagonal(2).cells
        )

        assertEquals(original.id, edited.id)
        assertEquals(19, edited.cellCount)

        assertEquals(
            9,
            engine.getState().board.cellCount
        )

        assertEquals(
            GridType.SQUARE,
            engine.getState().board.gridType
        )
    }

    @Test
    fun shouldRestoreBoardWithExistingId() {
        val original = CustomBoard.createDraft(
            name = "My Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )

        val restored = CustomBoard.restore(
            id = original.id,
            name = original.title,
            gridType = original.gridType,
            cells = original.definition.cells,
            status = original.status
        )

        assertEquals(original.id, restored.id)
        assertEquals(original.title, restored.title)
        assertEquals(original.gridType, restored.gridType)
        assertEquals(original.status, restored.status)

        assertEquals(
            original.definition.cells,
            restored.definition.cells
        )
    }

    @Test
    fun shouldRestorePublishedBoardAsNonEditable() {
        val board = CustomBoard.restore(
            id = "published-board-1",
            name = "Published Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells,
            status = BoardStatus.PUBLISHED
        )

        assertEquals(
            BoardStatus.PUBLISHED,
            board.status
        )

        assertFalse(board.isEditable)
    }

    @Test
    fun shouldRejectInvalidRestoredBoard() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            CustomBoard.restore(
                id = "invalid-board",
                name = "Invalid Board",
                gridType = GridType.SQUARE,
                cells = setOf(
                    CellPosition(0, 0)
                ),
                status = BoardStatus.DRAFT
            )
        }
    }

    private fun createDefaultBoard(): CustomBoard {
        return CustomBoard.createDraft(
            name = "My Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )
    }
}