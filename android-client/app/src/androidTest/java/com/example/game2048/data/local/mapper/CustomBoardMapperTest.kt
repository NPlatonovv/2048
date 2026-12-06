package com.example.game2048.data.local.mapper

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.domain.board.CustomBoard
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomBoardMapperTest {

    @Test
    fun shouldConvertDomainBoardToEntity() {
        val board = createBoard()

        val entity = CustomBoardMapper.toEntity(
            board = board,
            createdAt = 1000L,
            updatedAt = 2000L
        )

        assertEquals(board.id, entity.id)
        assertEquals(board.title, entity.title)
        assertEquals("HEXAGONAL", entity.gridType)
        assertEquals("DRAFT", entity.status)
        assertEquals(1000L, entity.createdAt)
        assertEquals(2000L, entity.updatedAt)

        assertTrue(
            entity.cellsJson.isNotBlank()
        )
    }

    @Test
    fun shouldRestoreCompleteBoardFromEntity() {
        val original = createBoard()

        val entity = CustomBoardMapper.toEntity(
            board = original,
            createdAt = 1000L,
            updatedAt = 2000L
        )

        val restored =
            CustomBoardMapper.toDomain(entity)

        assertEquals(original.id, restored.id)
        assertEquals(original.title, restored.title)
        assertEquals(original.status, restored.status)
        assertEquals(original.gridType, restored.gridType)

        assertEquals(
            original.definition.cells,
            restored.definition.cells
        )

        assertEquals(18, restored.cellCount)
    }

    @Test
    fun shouldPreservePublishedAndHiddenStatuses() {
        for (
        status in listOf(
            BoardStatus.PUBLISHED,
            BoardStatus.HIDDEN
        )
        ) {
            val original = CustomBoard.restore(
                id = "board-${status.name}",
                name = "Remote Board",
                gridType = GridType.SQUARE,
                cells = BoardFactory.square(3).cells,
                status = status
            )

            val restored = CustomBoardMapper.toDomain(
                CustomBoardMapper.toEntity(
                    original,
                    1000L,
                    2000L
                )
            )

            assertEquals(status, restored.status)
            assertFalse(restored.isEditable)
        }
    }

    @Test
    fun shouldRejectInvalidStoredGeometry() {
        val entity = CustomBoardMapper.toEntity(
            board = createBoard(),
            createdAt = 1000L,
            updatedAt = 2000L
        ).copy(
            cellsJson = """[{"x":0,"y":0}]"""
        )

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            CustomBoardMapper.toDomain(entity)
        }
    }

    private fun createBoard(): CustomBoard {
        return CustomBoard.createDraft(
            name = "Honeycomb",
            gridType = GridType.HEXAGONAL,
            cells = BoardFactory.hexagonal(2).cells -
                    CellPosition(0, 0)
        )
    }
}