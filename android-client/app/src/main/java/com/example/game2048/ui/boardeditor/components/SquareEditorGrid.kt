package com.example.game2048.ui.boardeditor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.game2048.core.CellPosition
import com.example.game2048.ui.boardeditor.EditorGrid

@Composable
fun SquareEditorGrid(
    selectedCells: Set<CellPosition>,
    onCellClick: (CellPosition) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val gridSize = EditorGrid.SQUARE_SIZE

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Ltr
    ) {
        Column(
            modifier = modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    MaterialTheme.colorScheme.surfaceVariant
                )
                .padding(6.dp)
                .testTag("square_editor_grid"),
            verticalArrangement =
                Arrangement.spacedBy(3.dp)
        ) {
            for (y in 0 until gridSize) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement =
                        Arrangement.spacedBy(3.dp)
                ) {
                    for (x in 0 until gridSize) {

                        val position = CellPosition(x, y)

                        EditorCell(
                            position = position,
                            isSelected =
                                position in selectedCells,
                            enabled = enabled,
                            onClick = {
                                onCellClick(position)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorCell(
    position: CellPosition,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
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
            .aspectRatio(1f)
            .clip(RoundedCornerShape(4.dp))
            .background(backgroundColor)
            .clickable(
                enabled = enabled,
                role = Role.Checkbox,
                onClick = onClick
            )
            .testTag(
                "editor_cell_${position.x()}_${position.y()}"
            )
            .semantics {
                selected = isSelected
                contentDescription =
                    "Cell ${position.x()}, ${position.y()}"
            }
    )
}