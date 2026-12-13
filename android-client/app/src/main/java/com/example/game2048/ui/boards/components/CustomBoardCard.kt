package com.example.game2048.ui.boards.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.ui.components.BoardPreview

@Composable
fun CustomBoardCard(
    board: CustomBoard,
    modifier: Modifier = Modifier,
    onPlay: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onPublish: (() -> Unit)? = null,
    onHide: (() -> Unit)? = null,
    onLeaderboard: (() -> Unit)? = null,
    showOnlineActions: Boolean = false
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement =
                Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(16.dp),
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                BoardPreview(
                    board = board.definition,
                    modifier = Modifier.size(88.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement =
                        Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = board.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "${gridTypeLabel(board.gridType)}" +
                                " · ${board.cellCount} cells",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant
                    )

                    Text(
                        text = statusLabel(board.status),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Button(
                onClick = {
                    onPlay?.invoke()
                },
                enabled = onPlay != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Play")
            }

            when (board.status) {
                BoardStatus.DRAFT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                onEdit?.invoke()
                            },
                            enabled = onEdit != null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Edit")
                        }

                        FilledTonalButton(
                            onClick = {
                                onDelete?.invoke()
                            },
                            enabled = onDelete != null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Delete")
                        }
                    }
                    if (showOnlineActions) {
                        FilledTonalButton(onClick = { onPublish?.invoke() }, enabled = onPublish != null,
                            modifier = Modifier.fillMaxWidth()) { Text("Publish") }
                    }
                }

                BoardStatus.PUBLISHED -> {
                    FilledTonalButton(
                        onClick = {
                            onHide?.invoke()
                        },
                        enabled = onHide != null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Hide")
                    }
                }

                BoardStatus.HIDDEN -> {
                    FilledTonalButton(
                        onClick = {
                            onPublish?.invoke()
                        },
                        enabled = onPublish != null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Publish")
                    }
                }
            }
            if (onLeaderboard != null && board.status != BoardStatus.DRAFT) {
                FilledTonalButton(onClick = onLeaderboard, modifier = Modifier.fillMaxWidth()) {
                    Text("Leaderboard")
                }
            }
        }
    }
}

private fun gridTypeLabel(
    gridType: GridType
): String {
    return when (gridType) {
        GridType.SQUARE -> "Square"
        GridType.HEXAGONAL -> "Hexagonal"
    }
}

private fun statusLabel(
    status: BoardStatus
): String {
    return when (status) {
        BoardStatus.DRAFT -> "Draft"
        BoardStatus.PUBLISHED -> "Published"
        BoardStatus.HIDDEN -> "Hidden"
    }
}