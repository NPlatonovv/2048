package com.example.game2048.ui.boardeditor

import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class EditorGridTest {

    @Test
    fun shouldProvideSquareWorkspace() {
        val cells = EditorGrid.availableCells(
            GridType.SQUARE
        )

        assertEquals(81, cells.size)

        assertTrue(
            cells.all {
                it.x() in 0..8 &&
                        it.y() in 0..8
            }
        )
    }

    @Test
    fun shouldProvideHexagonalWorkspace() {
        val cells = EditorGrid.availableCells(
            GridType.HEXAGONAL
        )

        assertEquals(61, cells.size)

        assertTrue(
            cells.all {
                abs(it.x()) <= 4 &&
                        abs(it.y()) <= 4 &&
                        abs(it.x() + it.y()) <= 4
            }
        )
    }

    @Test
    fun shouldProvideConnectedHexagonalWorkspace() {
        val definition = BoardDefinition(
            GridType.HEXAGONAL,
            EditorGrid.availableCells(
                GridType.HEXAGONAL
            )
        )

        assertEquals(61, definition.cellCount)

        assertTrue(
            definition.contains(
                CellPosition(0, 0)
            )
        )
    }

    @Test
    fun shouldProvideValidInitialShapes() {
        for (gridType in GridType.values()) {

            val cells = EditorGrid.initialCells(
                gridType
            )

            val workspace = EditorGrid.availableCells(
                gridType
            )

            val expectedCount = when (gridType) {
                GridType.SQUARE -> 16
                GridType.HEXAGONAL -> 19
            }

            assertEquals(expectedCount, cells.size)

            assertTrue(
                workspace.containsAll(cells)
            )

            val definition = BoardDefinition(
                gridType,
                cells
            )

            assertEquals(
                expectedCount,
                definition.cellCount
            )
        }
    }

    @Test
    fun shouldReturnOppositeGridType() {
        assertEquals(
            GridType.HEXAGONAL,
            EditorGrid.otherGridType(
                GridType.SQUARE
            )
        )

        assertEquals(
            GridType.SQUARE,
            EditorGrid.otherGridType(
                GridType.HEXAGONAL
            )
        )
    }
}