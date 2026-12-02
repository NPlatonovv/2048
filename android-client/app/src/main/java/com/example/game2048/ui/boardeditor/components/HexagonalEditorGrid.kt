package com.example.game2048.ui.boardeditor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.ui.boardeditor.EditorGrid

@Composable
fun HexagonalEditorGrid(
    selectedCells: Set<CellPosition>,
    onCellClick: (CellPosition) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val availableCells = remember {
        EditorGrid.availableCells(
            GridType.HEXAGONAL
        )
    }

    val currentOnCellClick by rememberUpdatedState(
        onCellClick
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Ltr
    ) {
        BoxWithConstraints(
            modifier = modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    MaterialTheme.colorScheme.surfaceVariant
                )
                .padding(6.dp)
                .testTag("hexagonal_editor_grid")
        ) {
            val geometry = remember(maxWidth, maxHeight) {
                HexEditorGeometry(
                    width = maxWidth.value,
                    height = maxHeight.value
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(enabled) {
                        if (enabled) {
                            detectTapGestures { offset ->

                                val touchGeometry =
                                    HexEditorGeometry(
                                        width =
                                            size.width.toFloat(),
                                        height =
                                            size.height.toFloat()
                                    )

                                val position =
                                    touchGeometry.cellAt(
                                        x = offset.x,
                                        y = offset.y
                                    )

                                if (position != null) {
                                    currentOnCellClick(position)
                                }
                            }
                        }
                    }
            ) {
                for (position in availableCells) {

                    key(position) {
                        val center =
                            geometry.centerOf(position)

                        val isSelected =
                            position in selectedCells

                        HexagonalEditorCell(
                            position = position,
                            isSelected = isSelected,
                            enabled = enabled,
                            onCellClick = {
                                currentOnCellClick(position)
                            },
                            modifier = Modifier
                                .absoluteOffset(
                                    x = (
                                            center.x -
                                                    geometry.tileWidth / 2f
                                            ).dp,
                                    y = (
                                            center.y -
                                                    geometry.tileHeight / 2f
                                            ).dp
                                )
                                .size(
                                    width =
                                        geometry.tileWidth.dp,
                                    height =
                                        geometry.tileHeight.dp
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HexagonalEditorCell(
    position: CellPosition,
    isSelected: Boolean,
    enabled: Boolean,
    onCellClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
            .copy(alpha = 0.12f)
    }

    Box(
        modifier = modifier
            .clip(EditorHexagonShape)
            .background(backgroundColor)
            .testTag(
                "editor_cell_${position.x()}_${position.y()}"
            )
            .semantics {
                role = Role.Checkbox

                selected = isSelected

                contentDescription =
                    "Cell ${position.x()}, ${position.y()}"

                if (enabled) {
                    onClick {
                        onCellClick()
                        true
                    }
                } else {
                    disabled()
                }
            }
    )
}

private object EditorHexagonShape : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {

        val width = size.width
        val height = size.height

        val path = Path().apply {

            moveTo(
                width / 2f,
                0f
            )

            lineTo(
                width,
                height / 4f
            )

            lineTo(
                width,
                height * 3f / 4f
            )

            lineTo(
                width / 2f,
                height
            )

            lineTo(
                0f,
                height * 3f / 4f
            )

            lineTo(
                0f,
                height / 4f
            )

            close()
        }

        return Outline.Generic(path)
    }
}