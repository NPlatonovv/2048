package com.example.game2048.ui.boardselection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.PlayableBoard
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.ui.components.BoardPreview

@Composable
fun SelectBoardScreen(
    onBack: () -> Unit,
    onPlay: ((PlayableBoard) -> Unit)? = null,
    modifier: Modifier = Modifier,
    customBoards: List<CustomBoard> = emptyList()
) {
    var selectedTab by rememberSaveable {
        mutableStateOf(0)
    }

    var selectedSquareId by rememberSaveable {
        mutableStateOf(StandardBoard.SQUARE_4.id)
    }

    var selectedHexagonalId by rememberSaveable {
        mutableStateOf(StandardBoard.HEX_19.id)
    }

    var selectedCustomId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val boards: List<PlayableBoard> =
        when (selectedTab) {
            0 -> StandardBoard.entries.filter {
                it.gridType == GridType.SQUARE
            }

            1 -> StandardBoard.entries.filter {
                it.gridType == GridType.HEXAGONAL
            }

            else -> customBoards
        }

    val selectedId = when (selectedTab) {
        0 -> selectedSquareId
        1 -> selectedHexagonalId
        else -> selectedCustomId
    }

    val selectedBoard = boards.firstOrNull {
        it.id == selectedId
    } ?: boards.firstOrNull()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    ),
                horizontalArrangement =
                    Arrangement.spacedBy(12.dp),
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text("Back")
                }

                Text(
                    text = "Select Board",
                    style =
                        MaterialTheme.typography.headlineMedium
                )
            }

            PrimaryTabRow(
                selectedTabIndex = selectedTab
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = {
                        selectedTab = 0
                    },
                    text = {
                        Text("Square")
                    }
                )

                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                    },
                    text = {
                        Text("Hexagonal")
                    }
                )

                Tab(
                    selected = selectedTab == 2,
                    onClick = {
                        selectedTab = 2
                    },
                    text = {
                        Text("Custom")
                    }
                )
            }

            if (boards.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment =
                            Alignment.CenterHorizontally,
                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No custom boards yet",
                            style =
                                MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text =
                                "Create a custom board in My Boards.",
                            style =
                                MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(
                        minSize = 140.dp
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement =
                        Arrangement.spacedBy(12.dp),
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = boards,
                        key = { it.id }
                    ) { board ->

                        PlayableBoardCard(
                            board = board,
                            isSelected =
                                board.id == selectedBoard?.id,
                            onClick = {
                                when (selectedTab) {
                                    0 -> {
                                        selectedSquareId =
                                            board.id
                                    }

                                    1 -> {
                                        selectedHexagonalId =
                                            board.id
                                    }

                                    else -> {
                                        selectedCustomId =
                                            board.id
                                    }
                                }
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
                enabled = selectedBoard != null &&
                        onPlay != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text("Play")
            }
        }
    }
}

@Composable
private fun PlayableBoardCard(
    board: PlayableBoard,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                selected = isSelected
            },
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment =
                Alignment.CenterHorizontally,
            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {
            BoardPreview(
                board = board.definition,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            )

            Text(
                text = board.title,
                style =
                    MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            val gridLabel = when (board.gridType) {
                GridType.SQUARE -> "Square"
                GridType.HEXAGONAL -> "Hexagonal"
            }

            Text(
                text = "$gridLabel · ${board.cellCount} cells",
                style =
                    MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme
                    .onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (board is CustomBoard) {
                Text(
                    text = when (board.status) {
                        BoardStatus.DRAFT -> "Draft"
                        BoardStatus.PUBLISHED -> "Published"
                        BoardStatus.HIDDEN -> "Hidden"
                    },
                    style =
                        MaterialTheme.typography.labelSmall,
                    color =
                        MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}