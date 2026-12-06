package com.example.game2048.data.local.serialization

import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardRecordKey
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.StandardBoard
import org.junit.Assert.*
import org.junit.Test

class BoardGeometryKeyCodecTest {

    @Test
    fun shouldEncodeStandardSquareBoard() {

        val key = BoardRecordKey.from(
            StandardBoard.SQUARE_3
        )

        assertEquals(
            "v1|SQUARE|0,0;0,1;0,2;1,0;1,1;1,2;2,0;2,1;2,2",
            BoardGeometryKeyCodec.encode(key)
        )
    }

    @Test
    fun shouldIgnoreCellIterationOrder() {

        val original = BoardRecordKey.from(
            StandardBoard.SQUARE_4
        )

        val reordered = original.copy(
            cells = original.cells
                .toList()
                .reversed()
                .toSet()
        )

        assertEquals(
            BoardGeometryKeyCodec.encode(original),
            BoardGeometryKeyCodec.encode(reordered)
        )
    }

    @Test
    fun shouldDistinguishGridTypes() {

        val cells = BoardFactory.square(3).cells

        val square = BoardRecordKey(
            boardId = "board",
            gridType = GridType.SQUARE,
            cells = cells
        )

        val hexagonal = square.copy(
            gridType = GridType.HEXAGONAL
        )

        assertNotEquals(
            BoardGeometryKeyCodec.encode(square),
            BoardGeometryKeyCodec.encode(hexagonal)
        )
    }

    @Test
    fun shouldDistinguishDifferentGeometry() {

        val original = CustomBoard.createDraft(
            name = "My Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )

        val edited = original.edit(
            name = original.title,
            gridType = GridType.SQUARE,
            cells = original.definition.cells -
                    CellPosition(1, 1)
        )

        assertEquals(
            original.id,
            edited.id
        )

        assertNotEquals(
            BoardGeometryKeyCodec.encode(
                BoardRecordKey.from(original)
            ),
            BoardGeometryKeyCodec.encode(
                BoardRecordKey.from(edited)
            )
        )
    }

    @Test
    fun shouldIgnoreBoardIdentifier() {

        val original = BoardRecordKey.from(
            StandardBoard.SQUARE_4
        )

        val another = original.copy(
            boardId = "another-board"
        )

        assertEquals(
            BoardGeometryKeyCodec.encode(original),
            BoardGeometryKeyCodec.encode(another)
        )
    }

    @Test
    fun shouldSupportNegativeCoordinates() {

        val key = BoardRecordKey.from(
            StandardBoard.HEX_7
        )

        assertEquals(
            "v1|HEXAGONAL|-1,0;-1,1;0,-1;0,0;0,1;1,-1;1,0",
            BoardGeometryKeyCodec.encode(key)
        )
    }

    @Test
    fun shouldGenerateUniqueKeysForStandardBoards() {

        val keys = StandardBoard.entries.map {
            BoardGeometryKeyCodec.encode(
                BoardRecordKey.from(it)
            )
        }

        assertEquals(
            StandardBoard.entries.size,
            keys.toSet().size
        )
    }
}