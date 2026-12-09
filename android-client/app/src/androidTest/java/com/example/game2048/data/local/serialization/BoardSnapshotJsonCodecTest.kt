package com.example.game2048.data.local.serialization

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardSnapshot
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.StandardBoard
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BoardSnapshotJsonCodecTest {

    @Test
    fun shouldRestoreEveryStandardBoard() {

        for (board in StandardBoard.entries) {

            val original =
                BoardSnapshot.from(board)

            val restored =
                BoardSnapshotJsonCodec.decode(
                    BoardSnapshotJsonCodec.encode(
                        original
                    )
                )

            assertSnapshotsEqual(
                original,
                restored
            )
        }
    }

    @Test
    fun shouldRestoreCustomSquareBoardWithHole() {
        val board = CustomBoard.createDraft(
            name = "Square Ring",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells -
                    CellPosition(1, 1)
        )

        val original =
            BoardSnapshot.from(board)

        val restored =
            BoardSnapshotJsonCodec.decode(
                BoardSnapshotJsonCodec.encode(original)
            )

        assertSnapshotsEqual(original, restored)

        assertFalse(
            restored.definition.contains(
                CellPosition(1, 1)
            )
        )
    }

    @Test
    fun shouldRestoreCustomHexagonalBoard() {
        val board = CustomBoard.createDraft(
            name = "Honeycomb",
            gridType = GridType.HEXAGONAL,
            cells = BoardFactory.hexagonal(2).cells -
                    CellPosition(0, 0)
        )

        val original = BoardSnapshot.from(board)

        val restored =
            BoardSnapshotJsonCodec.decode(
                BoardSnapshotJsonCodec.encode(original)
            )

        assertSnapshotsEqual(original, restored)
        assertEquals(18, restored.cellCount)
    }

    @Test
    fun shouldPreserveUnicodeBoardTitle() {
        val board = CustomBoard.createDraft(
            name = "Моё поле",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )

        val restored =
            BoardSnapshotJsonCodec.decode(
                BoardSnapshotJsonCodec.encode(
                    BoardSnapshot.from(board)
                )
            )

        assertEquals(
            "Моё поле",
            restored.title
        )
    }

    @Test
    fun shouldRejectUnsupportedFormatVersion() {
        val json = createJson()

        json.put("version", 999)

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            BoardSnapshotJsonCodec.decode(
                json.toString()
            )
        }
    }

    @Test
    fun shouldRejectUnknownGridType() {
        val json = createJson()

        json.put("gridType", "UNKNOWN")

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            BoardSnapshotJsonCodec.decode(
                json.toString()
            )
        }
    }

    @Test
    fun shouldRestoreMaximumSquareBoard() {
        val cells = buildSet {
            for (x in 0..8) for (y in 0..8) add(CellPosition(x, y))
        }
        val original = BoardSnapshot.from(CustomBoard.createDraft("Maximum Square", GridType.SQUARE, cells))
        val restored = BoardSnapshotJsonCodec.decode(BoardSnapshotJsonCodec.encode(original))
        assertSnapshotsEqual(original, restored)
        assertEquals(81, restored.cellCount)
    }

    private fun createJson(): JSONObject {

        return JSONObject(
            BoardSnapshotJsonCodec.encode(
                BoardSnapshot.from(
                    StandardBoard.SQUARE_4
                )
            )
        )
    }

    private fun assertSnapshotsEqual(
        expected: BoardSnapshot,
        actual: BoardSnapshot
    ) {
        assertEquals(expected.id, actual.id)
        assertEquals(expected.title, actual.title)
        assertEquals(expected.gridType, actual.gridType)

        assertEquals(
            expected.definition.cells,
            actual.definition.cells
        )
    }
}