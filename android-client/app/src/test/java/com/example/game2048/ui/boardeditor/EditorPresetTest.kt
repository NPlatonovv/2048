package com.example.game2048.ui.boardeditor

import com.example.game2048.core.GridType
import com.example.game2048.domain.board.CustomBoardValidator
import org.junit.Assert.*
import org.junit.Test

class EditorPresetTest {
    @Test
    fun squarePresetsFitAndAreConnected() {
        for (size in 3..9) {
            val cells = EditorGrid.squarePreset(size)
            assertEquals(size * size, cells.size)
            assertTrue(EditorGrid.availableCells(GridType.SQUARE).containsAll(cells))
            assertTrue(CustomBoardValidator.validate("Preset", GridType.SQUARE, cells).isValid)
        }
    }

    @Test
    fun hexagonalPresetsFitAndAreConnected() {
        for (radius in 1..4) {
            val cells = EditorGrid.hexagonalPreset(radius)
            assertEquals(1 + 3 * radius * (radius + 1), cells.size)
            assertTrue(EditorGrid.availableCells(GridType.HEXAGONAL).containsAll(cells))
            assertTrue(CustomBoardValidator.validate("Preset", GridType.HEXAGONAL, cells).isValid)
        }
    }

    @Test
    fun defaultsRemainUnchanged() {
        assertEquals(EditorGrid.squarePreset(4), EditorGrid.initialCells(GridType.SQUARE))
        assertEquals(EditorGrid.hexagonalPreset(2), EditorGrid.initialCells(GridType.HEXAGONAL))
    }

    @Test
    fun oversizedPresetsAreRejected() {
        assertTrue(runCatching { EditorGrid.squarePreset(10) }.isFailure)
        assertTrue(runCatching { EditorGrid.hexagonalPreset(5) }.isFailure)
    }
}
