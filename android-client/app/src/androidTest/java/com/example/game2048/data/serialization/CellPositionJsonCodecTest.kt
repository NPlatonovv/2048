package com.example.game2048.data.local.serialization

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import org.json.JSONException
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CellPositionJsonCodecTest {

    @Test
    fun shouldEncodeCellsInDeterministicOrder() {
        val cells = setOf(
            CellPosition(1, 0),
            CellPosition(0, 1),
            CellPosition(0, 0)
        )

        assertEquals(
            """[{"x":0,"y":0},{"x":0,"y":1},{"x":1,"y":0}]""",
            CellPositionJsonCodec.encode(cells)
        )
    }

    @Test
    fun shouldRestoreSquareBoardWithHole() {
        val cells = BoardFactory.square(3).cells -
                CellPosition(1, 1)

        val json = CellPositionJsonCodec.encode(cells)

        assertEquals(
            cells,
            CellPositionJsonCodec.decode(json)
        )
    }

    @Test
    fun shouldRestoreHexagonalCellsWithNegativeCoordinates() {
        val cells = BoardFactory.hexagonal(3).cells

        val json = CellPositionJsonCodec.encode(cells)

        val restored =
            CellPositionJsonCodec.decode(json)

        assertEquals(cells, restored)
        assertEquals(37, restored.size)
    }

    @Test
    fun shouldHandleEmptyCellSet() {
        assertEquals(
            "[]",
            CellPositionJsonCodec.encode(emptySet())
        )

        assertTrue(
            CellPositionJsonCodec.decode("[]")
                .isEmpty()
        )
    }

    @Test
    fun shouldRejectDuplicateCells() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            CellPositionJsonCodec.decode(
                """[{"x":0,"y":0},{"x":0,"y":0}]"""
            )
        }
    }

    @Test
    fun shouldRejectMissingCoordinate() {
        assertThrows(
            JSONException::class.java
        ) {
            CellPositionJsonCodec.decode(
                """[{"x":0}]"""
            )
        }
    }

    @Test
    fun shouldRejectFractionalCoordinate() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            CellPositionJsonCodec.decode(
                """[{"x":1.5,"y":0}]"""
            )
        }
    }

    @Test
    fun shouldRejectCoordinateOutsideIntegerRange() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            CellPositionJsonCodec.decode(
                """[{"x":2147483648,"y":0}]"""
            )
        }
    }

    @Test
    fun shouldRejectMalformedJson() {
        assertThrows(
            JSONException::class.java
        ) {
            CellPositionJsonCodec.decode(
                "not-json"
            )
        }
    }

    @Test
    fun shouldRejectCoordinateStoredAsString() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            CellPositionJsonCodec.decode(
                """[{"x":"1","y":0}]"""
            )
        }
    }
}