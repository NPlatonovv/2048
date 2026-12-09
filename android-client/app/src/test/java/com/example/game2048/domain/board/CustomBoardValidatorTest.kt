package com.example.game2048.domain.board

import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import org.junit.Assert.*
import org.junit.Test

class CustomBoardValidatorTest {

    @Test
    fun shouldAcceptValidSquareBoard() {
        val result = CustomBoardValidator.validate(
            name = "My Square Board",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )

        assertTrue(result.isValid)
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun shouldAcceptValidHexagonalBoard() {
        val result = CustomBoardValidator.validate(
            name = "My Hexagonal Board",
            gridType = GridType.HEXAGONAL,
            cells = BoardFactory.hexagonal(1).cells
        )

        assertTrue(result.isValid)
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun shouldRejectEmptyName() {
        val result = CustomBoardValidator.validate(
            name = "",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )

        assertFalse(result.isValid)

        assertEquals(
            setOf(BoardValidationError.EMPTY_NAME),
            result.errors
        )
    }

    @Test
    fun shouldRejectBlankName() {
        val result = CustomBoardValidator.validate(
            name = "   ",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )

        assertFalse(result.isValid)

        assertTrue(
            BoardValidationError.EMPTY_NAME in result.errors
        )
    }

    @Test
    fun shouldAcceptMaximumNameLength() {
        val result = CustomBoardValidator.validate(
            name = "A".repeat(
                CustomBoardValidator.MAX_NAME_LENGTH
            ),
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )

        assertTrue(result.isValid)
    }

    @Test
    fun shouldRejectTooLongName() {
        val result = CustomBoardValidator.validate(
            name = "A".repeat(
                CustomBoardValidator.MAX_NAME_LENGTH + 1
            ),
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )

        assertFalse(result.isValid)

        assertTrue(
            BoardValidationError.NAME_TOO_LONG in result.errors
        )
    }

    @Test
    fun shouldIgnoreOuterSpacesInName() {
        val result = CustomBoardValidator.validate(
            name = "   " +
                    "A".repeat(
                        CustomBoardValidator.MAX_NAME_LENGTH
                    ) +
                    "   ",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells
        )

        assertTrue(result.isValid)
    }

    @Test
    fun shouldRejectEmptyBoard() {
        val result = CustomBoardValidator.validate(
            name = "Empty Board",
            gridType = GridType.SQUARE,
            cells = emptySet()
        )

        assertFalse(result.isValid)

        assertEquals(
            setOf(BoardValidationError.TOO_FEW_CELLS),
            result.errors
        )
    }

    @Test
    fun shouldRejectTooFewCells() {
        val result = CustomBoardValidator.validate(
            name = "Small Board",
            gridType = GridType.SQUARE,
            cells = createSquareLine(
                CustomBoardValidator.MIN_CELLS - 1
            )
        )

        assertFalse(result.isValid)

        assertTrue(
            BoardValidationError.TOO_FEW_CELLS in result.errors
        )
    }

    @Test
    fun shouldAcceptMinimumCellCount() {
        val result = CustomBoardValidator.validate(
            name = "Minimum Board",
            gridType = GridType.SQUARE,
            cells = createSquareLine(
                CustomBoardValidator.MIN_CELLS
            )
        )

        assertTrue(result.isValid)
    }

    @Test
    fun shouldAcceptMaximumCellCount() {
        val result = CustomBoardValidator.validate(
            name = "Maximum Board",
            gridType = GridType.SQUARE,
            cells = buildSet {
                for (x in 0..8) for (y in 0..8) add(CellPosition(x, y))
            }
        )

        assertTrue(result.isValid)
    }

    @Test
    fun shouldRejectTooManyCells() {
        val result = CustomBoardValidator.validate(
            name = "Large Board",
            gridType = GridType.SQUARE,
            cells = buildSet {
                for (x in 0..8) for (y in 0..8) add(CellPosition(x, y))
                add(CellPosition(9, 0))
            }
        )

        assertFalse(result.isValid)

        assertTrue(
            BoardValidationError.TOO_MANY_CELLS in result.errors
        )
    }

    @Test
    fun shouldRejectDisconnectedSquareBoard() {
        val cells = setOf(
            CellPosition(0, 0),
            CellPosition(1, 0),
            CellPosition(0, 1),
            CellPosition(1, 1),

            CellPosition(4, 4),
            CellPosition(5, 4),
            CellPosition(4, 5),
            CellPosition(5, 5)
        )

        val result = CustomBoardValidator.validate(
            name = "Disconnected Board",
            gridType = GridType.SQUARE,
            cells = cells
        )

        assertFalse(result.isValid)

        assertEquals(
            setOf(BoardValidationError.DISCONNECTED_CELLS),
            result.errors
        )
    }

    @Test
    fun shouldRejectDiagonalOnlySquareConnection() {
        val cells = setOf(
            CellPosition(0, 0),
            CellPosition(1, 0),
            CellPosition(0, 1),
            CellPosition(1, 1),

            CellPosition(2, 2),
            CellPosition(3, 2),
            CellPosition(2, 3),
            CellPosition(3, 3)
        )

        val result = CustomBoardValidator.validate(
            name = "Diagonal Board",
            gridType = GridType.SQUARE,
            cells = cells
        )

        assertFalse(result.isValid)

        assertTrue(
            BoardValidationError.DISCONNECTED_CELLS in result.errors
        )
    }

    @Test
    fun shouldAcceptSquareBoardWithHole() {
        val cells = BoardFactory.square(3).cells -
                CellPosition(1, 1)

        val result = CustomBoardValidator.validate(
            name = "Square Ring",
            gridType = GridType.SQUARE,
            cells = cells
        )

        assertEquals(8, cells.size)
        assertTrue(result.isValid)
    }

    @Test
    fun shouldAcceptHexagonalBoardWithHole() {
        val cells = BoardFactory.hexagonal(2).cells -
                CellPosition(0, 0)

        val result = CustomBoardValidator.validate(
            name = "Hexagonal Ring",
            gridType = GridType.HEXAGONAL,
            cells = cells
        )

        assertEquals(18, cells.size)
        assertTrue(result.isValid)
    }

    @Test
    fun shouldRejectDisconnectedHexagonalBoard() {
        val cells = BoardFactory.hexagonal(1).cells +
                CellPosition(4, 0)

        val result = CustomBoardValidator.validate(
            name = "Disconnected Hexagonal Board",
            gridType = GridType.HEXAGONAL,
            cells = cells
        )

        assertFalse(result.isValid)

        assertTrue(
            BoardValidationError.DISCONNECTED_CELLS in result.errors
        )
    }

    @Test
    fun shouldUseCorrectHexagonalAdjacency() {
        val cells = (0 until 7).map {
            CellPosition(it - 3, 3 - it)
        }.toSet()

        val hexagonalResult =
            CustomBoardValidator.validate(
                name = "Hexagonal Line",
                gridType = GridType.HEXAGONAL,
                cells = cells
            )

        val squareResult =
            CustomBoardValidator.validate(
                name = "Square Line",
                gridType = GridType.SQUARE,
                cells = cells
            )

        assertTrue(hexagonalResult.isValid)
        assertFalse(squareResult.isValid)
    }

    @Test
    fun shouldReturnMultipleValidationErrors() {
        val result = CustomBoardValidator.validate(
            name = "   ",
            gridType = GridType.SQUARE,
            cells = emptySet()
        )

        assertFalse(result.isValid)

        assertEquals(
            setOf(
                BoardValidationError.EMPTY_NAME,
                BoardValidationError.TOO_FEW_CELLS
            ),
            result.errors
        )
    }

    @Test
    fun shouldAcceptMaximumHexagonalBoard() {
        val cells = buildSet {
            for (x in -4..4) for (y in -4..4) {
                if (kotlin.math.abs(x + y) <= 4) add(CellPosition(x, y))
            }
        }
        assertEquals(61, cells.size)
        assertTrue(CustomBoardValidator.validate("Hex", GridType.HEXAGONAL, cells).isValid)
        val invalid = CustomBoardValidator.validate("Hex", GridType.HEXAGONAL, cells + CellPosition(5, 0))
        assertTrue(BoardValidationError.TOO_MANY_CELLS in invalid.errors)
    }

    @Test
    fun shouldRejectOutOfBoundsPositions() {
        for (position in listOf(CellPosition(-1, 0), CellPosition(9, 0))) {
            assertFalse(CustomBoardValidator.isValidCellPosition(GridType.SQUARE, position))
        }
        for (position in listOf(CellPosition(5, 0), CellPosition(-5, 0), CellPosition(4, 4), CellPosition(-4, -4))) {
            assertFalse(CustomBoardValidator.isValidCellPosition(GridType.HEXAGONAL, position))
        }
        val result = CustomBoardValidator.validate("Square", GridType.SQUARE, createSquareLine(10))
        assertTrue(BoardValidationError.INVALID_CELL_POSITION in result.errors)
    }

    private fun createSquareLine(
        cellCount: Int
    ): Set<CellPosition> {

        return (0 until cellCount).map {
            CellPosition(it, 0)
        }.toSet()
    }
}