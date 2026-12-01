package com.example.game2048.ui.boardselection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.StandardBoard
import androidx.compose.ui.tooling.preview.Preview
import com.example.game2048.ui.theme.Game2048Theme

@Composable
fun SelectBoardScreen(
    onBack: () -> Unit,
    onPlay: ((StandardBoard) -> Unit)?,
    modifier: Modifier = Modifier
) {
    var category by rememberSaveable {
        mutableStateOf(BoardCategory.SQUARE)
    }

    var selectedBoardId by rememberSaveable {
        mutableStateOf<String?>(StandardBoard.SQUARE_4.id)
    }

    val boards = when (category) {
        BoardCategory.SQUARE -> {
            StandardBoard.entries.filter {
                it.gridType == GridType.SQUARE
            }
        }

        BoardCategory.HEX -> {
            StandardBoard.entries.filter {
                it.gridType == GridType.HEXAGONAL
            }
        }

        BoardCategory.CUSTOM -> {
            emptyList()
        }
    }

    val selectedBoard = boards.find {
        it.id == selectedBoardId
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onBack
            ) {
                Text("Back")
            }

            Text(
                text = "Select Board",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BoardCategory.entries.forEach { item ->
                FilterChip(
                    selected = category == item,
                    onClick = {
                        if (category != item) {
                            category = item
                            selectedBoardId = null
                        }
                    },
                    label = {
                        Text(item.title)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (boards.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No custom boards yet",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(
                    minSize = 140.dp
                ),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    vertical = 4.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = boards,
                    key = { it.id }
                ) { board ->
                    BoardCard(
                        board = board,
                        selected = selectedBoardId == board.id,
                        onClick = {
                            selectedBoardId = board.id
                        }
                    )
                }
            }
        }

        Button(
            onClick = {
                selectedBoard?.let { board ->
                    onPlay?.invoke(board)
                }
            },
            enabled = selectedBoard != null && onPlay != null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .heightIn(min = 56.dp)
        ) {
            Text(
                text = "Play",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Preview(
    name = "Select Board - Light",
    showBackground = true
)
@Composable
private fun SelectBoardLightPreview() {
    Game2048Theme(darkTheme = false) {
        SelectBoardScreen(
            onBack = {},
            onPlay = {}
        )
    }
}

@Preview(
    name = "Select Board - Dark",
    showBackground = true
)
@Composable
private fun SelectBoardDarkPreview() {
    Game2048Theme(darkTheme = true) {
        SelectBoardScreen(
            onBack = {},
            onPlay = {}
        )
    }
}