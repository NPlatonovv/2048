package com.example.game2048.ui.boardeditor.components

import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.ui.boardeditor.EditorGrid
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.sqrt

class HexEditorGeometryTest {

    private val geometry = HexEditorGeometry(
        width = 360f,
        height = 360f
    )

    @Test
    fun shouldPlaceCentralCellAtWorkspaceCenter() {
        val center = geometry.centerOf(
            CellPosition(0, 0)
        )

        assertEquals(
            180f,
            center.x,
            0.001f
        )

        assertEquals(
            180f,
            center.y,
            0.001f
        )
    }

    @Test
    fun shouldCalculateHorizontalNeighborPosition() {
        val center = geometry.centerOf(
            CellPosition(0, 0)
        )

        val neighbor = geometry.centerOf(
            CellPosition(1, 0)
        )

        assertEquals(
            geometry.radius * sqrt(3f),
            neighbor.x - center.x,
            0.001f
        )

        assertEquals(
            center.y,
            neighbor.y,
            0.001f
        )
    }

    @Test
    fun shouldCalculateDiagonalNeighborPosition() {
        val center = geometry.centerOf(
            CellPosition(0, 0)
        )

        val neighbor = geometry.centerOf(
            CellPosition(0, 1)
        )

        assertEquals(
            geometry.radius * sqrt(3f) / 2f,
            neighbor.x - center.x,
            0.001f
        )

        assertEquals(
            geometry.radius * 1.5f,
            neighbor.y - center.y,
            0.001f
        )
    }

    @Test
    fun shouldResolveEveryCellFromItsCenter() {
        val cells = EditorGrid.availableCells(
            GridType.HEXAGONAL
        )

        for (position in cells) {

            val center = geometry.centerOf(
                position
            )

            val resolved = geometry.cellAt(
                x = center.x,
                y = center.y
            )

            assertEquals(position, resolved)
        }
    }

    @Test
    fun shouldIgnoreTouchBetweenAdjacentCells() {
        val first = geometry.centerOf(
            CellPosition(0, 0)
        )

        val second = geometry.centerOf(
            CellPosition(1, 0)
        )

        val x = (first.x + second.x) / 2f
        val y = (first.y + second.y) / 2f

        assertNull(
            geometry.cellAt(x, y)
        )
    }

    @Test
    fun shouldIgnoreTouchOutsideVisibleHexagon() {
        val center = geometry.centerOf(
            CellPosition(4, 0)
        )

        val x = center.x +
                geometry.tileWidth * 0.49f

        val y = center.y -
                geometry.tileRadius * 0.9f

        assertNull(
            geometry.cellAt(x, y)
        )

        assertNull(
            geometry.cellAt(-10f, -10f)
        )

        assertNull(
            geometry.cellAt(Float.NaN, 0f)
        )

        val emptyGeometry = HexEditorGeometry(
            width = 0f,
            height = 0f
        )

        assertNull(
            emptyGeometry.cellAt(0f, 0f)
        )
    }
}