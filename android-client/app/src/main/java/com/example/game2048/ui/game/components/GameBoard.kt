package com.example.game2048.ui.game.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GameState
import com.example.game2048.core.GridType
import com.example.game2048.ui.game.animation.MoveAnimation
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

private const val MOVEMENT_PHASE = 120f / 220f

private data class CellBounds(
    val x: Dp,
    val y: Dp,
    val width: Dp,
    val height: Dp
)

@Composable
fun GameBoard(
    state: GameState,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    animation: MoveAnimation? = null,
    animationProgress: Float = 1f
) {
    val gridType = state.board.gridType

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Ltr
    ) {
        BoxWithConstraints(
            modifier = modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    TileColors.boardBackground(darkTheme)
                )
                .padding(6.dp)
        ) {
            val width = maxWidth
            val height = maxHeight

            val bounds = remember(
                state.board,
                width,
                height
            ) {
                when (gridType) {
                    GridType.SQUARE -> {
                        calculateSquareBounds(
                            state.board,
                            width,
                            height
                        )
                    }

                    GridType.HEXAGONAL -> {
                        calculateHexagonalBounds(
                            state.board,
                            width,
                            height
                        )
                    }
                }
            }

            for (cellBounds in bounds.values) {
                PositionedTile(
                    value = 0L,
                    bounds = cellBounds,
                    gridType = gridType,
                    darkTheme = darkTheme
                )
            }

            if (
                animation != null &&
                animationProgress < MOVEMENT_PHASE
            ) {
                val fraction = FastOutSlowInEasing.transform(
                    (animationProgress / MOVEMENT_PHASE)
                        .coerceIn(0f, 1f)
                )

                for (motion in animation.motions) {

                    val from = bounds.getValue(
                        motion.from()
                    )

                    val to = bounds.getValue(
                        motion.to()
                    )

                    val animatedBounds = from.copy(
                        x = from.x +
                                (to.x - from.x) * fraction,

                        y = from.y +
                                (to.y - from.y) * fraction
                    )

                    PositionedTile(
                        value = motion.value(),
                        bounds = animatedBounds,
                        gridType = gridType,
                        darkTheme = darkTheme
                    )
                }
            } else {
                val effectProgress = if (animation != null) {
                    (
                            (animationProgress - MOVEMENT_PHASE) /
                                    (1f - MOVEMENT_PHASE)
                            ).coerceIn(0f, 1f)
                } else {
                    1f
                }

                for ((cell, value) in state.tiles) {

                    val tileScale = when {
                        animation == null -> 1f

                        cell == animation.spawnedCell -> {
                            FastOutSlowInEasing.transform(
                                effectProgress
                            )
                        }

                        cell in animation.mergedCells -> {
                            1f + 0.12f *
                                    sin(
                                        PI * effectProgress
                                    ).toFloat()
                        }

                        else -> 1f
                    }

                    PositionedTile(
                        value = value,
                        bounds = bounds.getValue(cell),
                        gridType = gridType,
                        darkTheme = darkTheme,
                        tileScale = tileScale
                    )
                }
            }
        }
    }
}

@Composable
private fun PositionedTile(
    value: Long,
    bounds: CellBounds,
    gridType: GridType,
    darkTheme: Boolean,
    tileScale: Float = 1f
) {
    GameTile(
        value = value,
        gridType = gridType,
        cellSize = minOf(
            bounds.width,
            bounds.height
        ),
        darkTheme = darkTheme,
        modifier = Modifier
            .absoluteOffset(
                x = bounds.x,
                y = bounds.y
            )
            .size(
                width = bounds.width,
                height = bounds.height
            )
            .graphicsLayer {
                scaleX = tileScale
                scaleY = tileScale
            }
    )
}

private fun calculateSquareBounds(
    board: BoardDefinition,
    width: Dp,
    height: Dp
): Map<CellPosition, CellBounds> {

    val cells = board.cells

    val minX = cells.minOf { it.x() }
    val maxX = cells.maxOf { it.x() }

    val minY = cells.minOf { it.y() }
    val maxY = cells.maxOf { it.y() }

    val columns = maxX.toLong() - minX + 1L
    val rows = maxY.toLong() - minY + 1L

    val cellSize = minOf(
        width.value / columns.toFloat(),
        height.value / rows.toFloat()
    ).dp

    val gap = cellSize * 0.08f

    val tileSize = cellSize - gap

    val boardWidth = cellSize * columns.toFloat()
    val boardHeight = cellSize * rows.toFloat()

    val offsetX = (width - boardWidth) / 2f
    val offsetY = (height - boardHeight) / 2f

    return cells.associateWith { cell ->

        val x = offsetX +
                cellSize *
                (cell.x().toLong() - minX).toFloat() +
                gap / 2f

        val y = offsetY +
                cellSize *
                (cell.y().toLong() - minY).toFloat() +
                gap / 2f

        CellBounds(
            x = x,
            y = y,
            width = tileSize,
            height = tileSize
        )
    }
}

private fun calculateHexagonalBounds(
    board: BoardDefinition,
    width: Dp,
    height: Dp
): Map<CellPosition, CellBounds> {

    val sqrt3 = sqrt(3f)

    val centers = board.cells.associateWith { cell ->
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

    val scale = minOf(
        width.value / boardWidth,
        height.value / boardHeight
    )

    val radius = scale * 0.92f

    val tileWidth = (sqrt3 * radius).dp
    val tileHeight = (2f * radius).dp

    val offsetX = (
            width.value - boardWidth * scale
            ) / 2f

    val offsetY = (
            height.value - boardHeight * scale
            ) / 2f

    return centers.mapValues { (_, center) ->

        val centerX = offsetX +
                (center.first - minX) * scale

        val centerY = offsetY +
                (center.second - minY) * scale

        CellBounds(
            x = centerX.dp - tileWidth / 2f,
            y = centerY.dp - tileHeight / 2f,
            width = tileWidth,
            height = tileHeight
        )
    }
}