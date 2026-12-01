package com.example.game2048.ui.game.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Size
import com.example.game2048.core.GridType

@Composable
fun GameTile(
    value: Long,
    gridType: GridType,
    cellSize: Dp,
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = when (gridType) {
        GridType.SQUARE -> RoundedCornerShape(
            (cellSize.value * 0.10f).dp
        )

        GridType.HEXAGONAL -> HexagonShape
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                TileColors.background(
                    value = value,
                    darkTheme = darkTheme
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (value != 0L) {
            val digitCount = value.toString().length

            val fontSize = minOf(
                cellSize.value * 0.42f,
                cellSize.value / (digitCount * 0.65f),
                36f
            )

            val fontScale = LocalDensity.current.fontScale

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value.toString(),
                    color = TileColors.foreground(value),
                    fontWeight = FontWeight.Bold,
                    fontSize = (fontSize / fontScale).sp,
                    lineHeight = (fontSize / fontScale).sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

private object HexagonShape : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val width = size.width
        val height = size.height

        val path = Path().apply {
            moveTo(width / 2f, 0f)

            lineTo(width, height / 4f)

            lineTo(width, height * 3f / 4f)

            lineTo(width / 2f, height)

            lineTo(0f, height * 3f / 4f)

            lineTo(0f, height / 4f)

            close()
        }

        return Outline.Generic(path)
    }
}