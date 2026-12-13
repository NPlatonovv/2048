package com.example.game2048.ui.online

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game2048.data.online.OnlineRepository
import com.example.game2048.data.online.Ranking
import com.example.game2048.data.online.onlineError
import com.example.game2048.domain.board.PlayableBoard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class RankingUiState(val boardId: String? = null, val viewer: UUID? = null,
                          val busy: Boolean = false, val ranking: Ranking? = null,
                          val message: String? = null)

class LeaderboardViewModel(private val repository: OnlineRepository) : ViewModel() {
    private val mutable = MutableStateFlow(RankingUiState())
    val state = mutable.asStateFlow()
    private var job: Job? = null
    private var generation = 0L

    fun load(id: String, viewer: UUID?) {
        val request = ++generation
        job?.cancel()
        mutable.value = RankingUiState(id, viewer, busy = true)
        job = viewModelScope.launch {
            try {
                val result = repository.ranking(id, viewer)
                if (request == generation) mutable.value = RankingUiState(id, viewer, ranking = result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (request == generation) mutable.value = RankingUiState(id, viewer, message = onlineError(e))
            }
        }
    }
}

@Composable
fun LeaderboardScreen(boards: List<PlayableBoard>, initialId: String?, viewer: UUID?,
                      model: LeaderboardViewModel, onBack: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(initialId ?: "square-4") }
    var menu by remember { mutableStateOf(false) }
    val state by model.state.collectAsStateWithLifecycle()
    val visible = state.takeIf { it.boardId == selected && it.viewer == viewer }
    LaunchedEffect(selected, viewer) { model.load(selected, viewer) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Leaderboard", style = MaterialTheme.typography.headlineMedium)
        }
        Box {
            OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) {
                Text(boards.firstOrNull { it.id == selected }?.title ?: "Community board", maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                boards.distinctBy { it.id }.forEach { board ->
                    DropdownMenuItem(text = { Text(board.title) }, onClick = { selected = board.id; menu = false })
                }
            }
        }
        Button(onClick = { model.load(selected, viewer) }, enabled = visible?.busy != true) { Text("Refresh") }
        if (visible == null || visible.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        visible?.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        val ranking = visible?.ranking
        if (ranking != null) {
            Text("${ranking.totalPlayers} players · Top 10")
            val personal = ranking.currentPlayerEntry
            if (viewer == null) Text("Sign in to see your personal rank.")
            else if (personal == null) Text("No submitted score yet.")
            else Text("Your rank: #${personal.position} · Best: ${personal.bestScore}", style = MaterialTheme.typography.titleMedium)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ranking.topEntries.isEmpty()) item { Text("No scores yet.") }
                items(ranking.topEntries, key = { it.playerId.toString() }) { entry ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("#${entry.position}")
                            Text(entry.nickname, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(entry.bestScore.toString())
                        }
                    }
                }
            }
        }
    }
}
