package com.example.game2048.ui.boardeditor.components

import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.ui.boardeditor.EditorGrid
import kotlin.math.abs
import kotlin.math.sqrt

internal data class HexCenter(
    val x: Float,
    val y: Float
)

internal class HexEditorGeometry(
    private val width: Float,
    private val height: Float
) {

    private val sqrt3 = sqrt(3f)

    private val workspaceRadius =
        EditorGrid.HEXAGONAL_RADIUS

    val radius: Float = minOf(
        width / (sqrt3 * (2 * workspaceRadius + 1)),
        height / (3 * workspaceRadius + 2)
    ).coerceAtLeast(0f)

    val tileRadius: Float = radius * 0.94f

    val tileWidth: Float
        get() = sqrt3 * tileRadius

    val tileHeight: Float
        get() = 2f * tileRadius

    fun centerOf(
        position: CellPosition
    ): HexCenter {

        val q = position.x()
        val r = position.y()

        return HexCenter(
            x = width / 2f +
                    radius * sqrt3 * (q + r / 2f),

            y = height / 2f +
                    radius * 1.5f * r
        )
    }

    fun cellAt(
        x: Float,
        y: Float
    ): CellPosition? {

        if (
            radius <= 0f ||
            !x.isFinite() ||
            !y.isFinite()
        ) {
            return null
        }

        return EditorGrid
            .availableCells(GridType.HEXAGONAL)
            .firstOrNull { position ->

                val center = centerOf(position)

                val dx = abs(x - center.x)
                val dy = abs(y - center.y)

                dx <= tileWidth / 2f &&
                        dy <= tileRadius &&
                        dx / sqrt3 + dy <= tileRadius
            }
    }
}