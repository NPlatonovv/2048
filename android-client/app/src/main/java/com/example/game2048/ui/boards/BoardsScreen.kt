package com.example.game2048.ui.boards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.ui.boards.components.CustomBoardCard

@Composable
fun BoardsScreen(
    uiState: BoardsUiState,
    onTabSelected: (BoardsTab) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onCreateBoard: (() -> Unit)? = null,
    onPlay: ((CustomBoard) -> Unit)? = null,
    onEdit: ((CustomBoard) -> Unit)? = null,
    onDelete: ((CustomBoard) -> Unit)? = null,
    onPublish: ((CustomBoard) -> Unit)? = null,
    onHide: ((CustomBoard) -> Unit)? = null
) {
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
                verticalAlignment =
                    Alignment.CenterVertically,
                horizontalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = onBack
                ) {
                    Text("Back")
                }

                Text(
                    text = "Boards",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            PrimaryTabRow(
                selectedTabIndex = uiState.selectedTab.ordinal
            ) {
                Tab(
                    selected = uiState.selectedTab ==
                            BoardsTab.MY_BOARDS,
                    onClick = {
                        onTabSelected(BoardsTab.MY_BOARDS)
                    },
                    text = {
                        Text("My Boards")
                    }
                )

                Tab(
                    selected = uiState.selectedTab ==
                            BoardsTab.BROWSE_BOARDS,
                    onClick = {
                        onTabSelected(BoardsTab.BROWSE_BOARDS)
                    },
                    text = {
                        Text("Browse Boards")
                    }
                )
            }

            when (uiState.selectedTab) {
                BoardsTab.MY_BOARDS -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                onCreateBoard?.invoke()
                            },
                            enabled = onCreateBoard != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text("Create Board")
                        }

                        if (uiState.myBoards.isEmpty()) {
                            EmptyBoardsContent(
                                title = "No boards yet",
                                message =
                                    "Create your first custom board.",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = 16.dp
                                ),
                                verticalArrangement =
                                    Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = uiState.myBoards,
                                    key = { it.id }
                                ) { board ->

                                    CustomBoardCard(
                                        board = board,
                                        onPlay = onPlay?.let {
                                            { it(board) }
                                        },
                                        onEdit = onEdit?.let {
                                            { it(board) }
                                        },
                                        onDelete = onDelete?.let {
                                            { it(board) }
                                        },
                                        onPublish = onPublish?.let {
                                            { it(board) }
                                        },
                                        onHide = onHide?.let {
                                            { it(board) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                BoardsTab.BROWSE_BOARDS -> {
                    if (uiState.browseBoards.isEmpty()) {
                        EmptyBoardsContent(
                            title = "Community boards",
                            message =
                                "Community boards are not available yet.",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement =
                                Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = uiState.browseBoards,
                                key = { it.id }
                            ) { board ->

                                CommunityBoardCard(
                                    board = board,
                                    onPlay = onPlay?.let {
                                        { it(board) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyBoardsContent(
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment =
                Alignment.CenterHorizontally,
            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )

            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme
                    .onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CommunityBoardCard(
    board: CustomBoard,
    onPlay: (() -> Unit)?
) {
    androidx.compose.material3.OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement =
                Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = board.title,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "${board.cellCount} cells",
                style = MaterialTheme.typography.bodyMedium
            )

            Button(
                onClick = {
                    onPlay?.invoke()
                },
                enabled = onPlay != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Play")
            }
        }
    }
}