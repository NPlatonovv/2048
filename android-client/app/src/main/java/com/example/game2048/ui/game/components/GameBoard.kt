package com.example.game2048.ui.game.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.game2048.core.GameState
import com.example.game2048.core.GridType
import kotlin.math.sqrt

@Composable
fun GameBoard(
    state: GameState,
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(
                TileColors.boardBackground(darkTheme)
            )
            .padding(6.dp)
    ) {
        when (state.board.gridType) {
            GridType.SQUARE -> {
                SquareGameBoard(
                    state = state,
                    darkTheme = darkTheme
                )
            }

            GridType.HEXAGONAL -> {
                HexagonalGameBoard(
                    state = state,
                    darkTheme = darkTheme
                )
            }
        }
    }
}

@Composable
private fun SquareGameBoard(
    state: GameState,
    darkTheme: Boolean
) {
    val cells = state.board.cells

    val minX = cells.minOf { it.x() }
    val maxX = cells.maxOf { it.x() }

    val minY = cells.minOf { it.y() }
    val maxY = cells.maxOf { it.y() }

    val columns = maxX.toLong() - minX + 1L
    val rows = maxY.toLong() - minY + 1L

    BoxWithConstraints(
        modifier = Modifier.aspectRatio(1f)
    ) {
        val cellSize = minOf(
            maxWidth.value / columns.toFloat(),
            maxHeight.value / rows.toFloat()
        ).dp

        val gap = cellSize * 0.08f

        val tileSize = cellSize - gap

        val boardWidth = cellSize * columns.toFloat()
        val boardHeight = cellSize * rows.toFloat()

        val offsetX = (maxWidth - boardWidth) / 2f
        val offsetY = (maxHeight - boardHeight) / 2f

        for (cell in cells) {
            val x = offsetX +
                    cellSize *
                    (cell.x().toLong() - minX).toFloat() +
                    gap / 2f

            val y = offsetY +
                    cellSize *
                    (cell.y().toLong() - minY).toFloat() +
                    gap / 2f

            GameTile(
                value = state.getTileValue(cell),
                gridType = GridType.SQUARE,
                cellSize = tileSize,
                darkTheme = darkTheme,
                modifier = Modifier
                    .absoluteOffset(x = x, y = y)
                    .size(tileSize)
            )
        }
    }
}

@Composable
private fun HexagonalGameBoard(
    state: GameState,
    darkTheme: Boolean
) {
    val cells = state.board.cells

    val sqrt3 = sqrt(3f)

    val centers = cells.associateWith { cell ->
        Pair(
            sqrt3 * (cell.x() + cell.y() / 2f),
            1.5f * cell.y()
        )
    }

    val minX = centers.values.minOf {
        it.first
    } - sqrt3 / 2f

    val maxX = centers.values.maxOf {
        it.first
    } + sqrt3 / 2f

    val minY = centers.values.minOf {
        it.second
    } - 1f

    val maxY = centers.values.maxOf {
        it.second
    } + 1f

    val boardWidth = maxX - minX
    val boardHeight = maxY - minY

    BoxWithConstraints(
        modifier = Modifier.aspectRatio(1f)
    ) {
        val scale = minOf(
            maxWidth.value / boardWidth,
            maxHeight.value / boardHeight
        )

        val radius = scale * 0.92f

        val tileWidth = (sqrt3 * radius).dp
        val tileHeight = (2f * radius).dp

        val offsetX = (
                maxWidth.value - boardWidth * scale
                ) / 2f

        val offsetY = (
                maxHeight.value - boardHeight * scale
                ) / 2f

        for ((cell, center) in centers) {
            val centerX = offsetX +
                    (center.first - minX) * scale

            val centerY = offsetY +
                    (center.second - minY) * scale

            val x = centerX.dp - tileWidth / 2f
            val y = centerY.dp - tileHeight / 2f

            GameTile(
                value = state.getTileValue(cell),
                gridType = GridType.HEXAGONAL,
                cellSize = tileWidth,
                darkTheme = darkTheme,
                modifier = Modifier
                    .absoluteOffset(x = x, y = y)
                    .size(
                        width = tileWidth,
                        height = tileHeight
                    )
            )
        }
    }
}