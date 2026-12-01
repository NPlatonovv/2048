package com.example.game2048.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.GridType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun BoardPreview(
    board: BoardDefinition,
    modifier: Modifier = Modifier
) {
    val cellColor = MaterialTheme.colorScheme.primary.copy(
        alpha = 0.30f
    )

    Canvas(
        modifier = modifier.aspectRatio(1f)
    ) {
        when (board.gridType) {
            GridType.SQUARE -> {
                drawSquareBoard(board, cellColor)
            }

            GridType.HEXAGONAL -> {
                drawHexagonalBoard(board, cellColor)
            }
        }
    }
}

private fun DrawScope.drawSquareBoard(
    board: BoardDefinition,
    color: androidx.compose.ui.graphics.Color
) {
    val cells = board.cells

    val minX = cells.minOf { it.x() }
    val maxX = cells.maxOf { it.x() }
    val minY = cells.minOf { it.y() }
    val maxY = cells.maxOf { it.y() }

    val columns = maxX - minX + 1
    val rows = maxY - minY + 1

    val cellSize = minOf(
        size.width / columns,
        size.height / rows
    )

    val gap = cellSize * 0.10f

    val boardWidth = columns * cellSize
    val boardHeight = rows * cellSize

    val offsetX = (size.width - boardWidth) / 2f
    val offsetY = (size.height - boardHeight) / 2f

    for (cell in cells) {
        val x = offsetX +
                (cell.x() - minX) * cellSize +
                gap / 2f

        val y = offsetY +
                (cell.y() - minY) * cellSize +
                gap / 2f

        drawRoundRect(
            color = color,
            topLeft = Offset(x, y),
            size = Size(
                cellSize - gap,
                cellSize - gap
            ),
            cornerRadius = CornerRadius(
                cellSize * 0.10f
            )
        )
    }
}

private fun DrawScope.drawHexagonalBoard(
    board: BoardDefinition,
    color: androidx.compose.ui.graphics.Color
) {
    val sqrt3 = sqrt(3f)

    val centers = board.cells.map { cell ->
        Offset(
            x = sqrt3 * (cell.x() + cell.y() / 2f),
            y = 1.5f * cell.y()
        )
    }

    val minX = centers.minOf { it.x } - sqrt3 / 2f
    val maxX = centers.maxOf { it.x } + sqrt3 / 2f

    val minY = centers.minOf { it.y } - 1f
    val maxY = centers.maxOf { it.y } + 1f

    val boardWidth = maxX - minX
    val boardHeight = maxY - minY

    val scale = minOf(
        size.width / boardWidth,
        size.height / boardHeight
    )

    val offsetX =
        (size.width - boardWidth * scale) / 2f

    val offsetY =
        (size.height - boardHeight * scale) / 2f

    val radius = scale * 0.92f

    for (center in centers) {
        val centerX = offsetX +
                (center.x - minX) * scale

        val centerY = offsetY +
                (center.y - minY) * scale

        val path = Path()

        for (i in 0 until 6) {
            val angle = (60.0 * i - 90.0) * PI / 180.0

            val x = centerX +
                    radius * cos(angle).toFloat()

            val y = centerY +
                    radius * sin(angle).toFloat()

            if (i == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }

        path.close()

        drawPath(
            path = path,
            color = color
        )
    }
}