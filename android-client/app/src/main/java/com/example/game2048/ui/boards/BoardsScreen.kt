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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.game2048.ui.components.BoardPreview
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
    onHide: ((CustomBoard) -> Unit)? = null,
    onSync: (() -> Unit)? = null,
    onSearch: ((String) -> Unit)? = null,
    onLoadMore: (() -> Unit)? = null,
    onDownload: ((CustomBoard) -> Unit)? = null,
    onRemoveDownload: ((CustomBoard) -> Unit)? = null,
    onLeaderboard: ((CustomBoard) -> Unit)? = null,
    onDismissOnlineMessage: (() -> Unit)? = null
) {
    var searchText by rememberSaveable { mutableStateOf(uiState.search) }
    val onlineBusy = uiState.myBusy || uiState.browseBusy || uiState.actionBusy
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

            if (uiState.onlineMessage != null) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(uiState.onlineMessage, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { onDismissOnlineMessage?.invoke() }) { Text("Dismiss") }
                }
            }
            if (onlineBusy) {
                androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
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

                        if (uiState.onlineAvailable) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (uiState.canManageOnline) "Your server boards and local drafts" else "Sign in to publish boards",
                                    modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { onSync?.invoke() },
                                    enabled = uiState.canManageOnline && onSync != null && !onlineBusy) { Text("Sync") }
                            }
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
                                        onEdit = onEdit?.takeUnless { uiState.actionBusy }?.let {
                                            { it(board) }
                                        },
                                        onDelete = onDelete?.takeUnless { uiState.actionBusy }?.let {
                                            { it(board) }
                                        },
                                        onPublish = onPublish?.takeUnless { onlineBusy || (uiState.onlineAvailable && !uiState.canManageOnline) }?.let {
                                            { it(board) }
                                        },
                                        onHide = onHide?.takeUnless { onlineBusy || (uiState.onlineAvailable && !uiState.canManageOnline) }?.let {
                                            { it(board) }
                                        },
                                        onLeaderboard = onLeaderboard?.let { { it(board) } },
                                        showOnlineActions = uiState.onlineAvailable || onPublish != null
                                    )
                                }
                            }
                        }
                    }
                }

                BoardsTab.BROWSE_BOARDS -> {
                    if (!uiState.onlineAvailable) {
                        if (uiState.browseBoards.isEmpty()) {
                            EmptyBoardsContent("Community boards", "Community boards are not available yet.",
                                Modifier.weight(1f).fillMaxWidth())
                        } else {
                            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                                items(uiState.browseBoards, key = { it.id }) { board ->
                                    CommunityBoardCard(board, onPlay = onPlay?.let { { it(board) } })
                                }
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = searchText, onValueChange = { if (it.length <= 50) searchText = it },
                                label = { Text("Search boards") }, singleLine = true, modifier = Modifier.weight(1f))
                            Button(onClick = { onSearch?.invoke(searchText) }, enabled = !onlineBusy && onSearch != null) { Text("Search") }
                        }
                        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (uiState.downloadedBoards.isNotEmpty()) {
                                item { Text("Downloaded · available offline", style = MaterialTheme.typography.titleMedium) }
                                items(uiState.downloadedBoards, key = { "download-${it.id}" }) { board ->
                                    CommunityBoardCard(board, onPlay = onPlay?.let { { it(board) } },
                                        onRemove = onRemoveDownload?.takeUnless { onlineBusy }?.let { { it(board) } },
                                        onLeaderboard = onLeaderboard?.let { { it(board) } })
                                }
                            }
                            item { Text("Community boards", style = MaterialTheme.typography.titleMedium) }
                            if (uiState.browseBoards.isEmpty() && !uiState.browseBusy) {
                                item { Text(if (uiState.catalogLoaded) "No matching boards." else "Search to load the catalog.") }
                            }
                            items(uiState.browseBoards, key = { "catalog-${it.id}" }) { board ->
                                val downloaded = uiState.downloadedBoards.firstOrNull { it.id == board.id }
                                CommunityBoardCard(board, owner = uiState.catalogOwners[board.id],
                                    onPlay = downloaded?.let { saved -> onPlay?.let { { it(saved) } } },
                                    onDownload = onDownload?.takeUnless { onlineBusy }?.let { { it(board) } },
                                    showDownload = true,
                                    downloadLabel = if (downloaded == null) "Download" else "Update Download",
                                    onLeaderboard = onLeaderboard?.let { { it(board) } })
                            }
                            if (uiState.hasMore) item {
                                Button(onClick = { onLoadMore?.invoke() }, enabled = !onlineBusy && onLoadMore != null,
                                    modifier = Modifier.fillMaxWidth()) { Text("Load More") }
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
    onPlay: (() -> Unit)?,
    owner: String? = null,
    onDownload: (() -> Unit)? = null,
    showDownload: Boolean = false,
    downloadLabel: String = "Download",
    onRemove: (() -> Unit)? = null,
    onLeaderboard: (() -> Unit)? = null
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BoardPreview(board.definition, Modifier.size(72.dp))
                Column(Modifier.weight(1f)) {
                    Text(board.title, style = MaterialTheme.typography.titleMedium)
                    if (owner != null) Text("By $owner", style = MaterialTheme.typography.bodySmall)
                }
            }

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
            if (showDownload) Button(onClick = { onDownload?.invoke() }, enabled = onDownload != null,
                modifier = Modifier.fillMaxWidth()) { Text(downloadLabel) }
            if (onRemove != null) TextButton(onClick = onRemove) { Text("Remove Download") }
            if (onLeaderboard != null) TextButton(onClick = onLeaderboard) { Text("Leaderboard") }
        }
    }
}