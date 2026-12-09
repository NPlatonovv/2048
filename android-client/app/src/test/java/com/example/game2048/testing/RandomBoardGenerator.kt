package com.example.game2048.testing

import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.CustomBoardValidator
import com.example.game2048.ui.boardeditor.EditorGrid
import kotlin.random.Random

class RandomBoardGenerator(
    private val random: Random
) {

    fun generate(
        gridType: GridType,
        cellCount: Int
    ): CustomBoard {

        require(
            cellCount in
                    CustomBoardValidator.MIN_CELLS..
                    CustomBoardValidator.maxCells(gridType)
        ) {
            "Invalid cell count"
        }

        val workspace = EditorGrid.availableCells(
            gridType
        )

        val start = workspace
            .sortedWith(
                compareBy<CellPosition> { it.x() }
                    .thenBy { it.y() }
            )
            .random(random)

        val selected = mutableSetOf(start)

        while (selected.size < cellCount) {

            val candidates = selected
                .flatMap { position ->
                    gridType.directions.map { direction ->
                        position.move(direction)
                    }
                }
                .filter { position ->
                    position in workspace &&
                            position !in selected
                }
                .distinct()
                .sortedWith(
                    compareBy<CellPosition> { it.x() }
                        .thenBy { it.y() }
                )

            check(candidates.isNotEmpty()) {
                "Unable to expand board"
            }

            selected.add(
                candidates.random(random)
            )
        }

        return CustomBoard.createDraft(
            name = "Generated Board $cellCount",
            gridType = gridType,
            cells = selected
        )
    }
}