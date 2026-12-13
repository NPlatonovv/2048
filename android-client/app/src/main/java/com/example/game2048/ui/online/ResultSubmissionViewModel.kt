package com.example.game2048.ui.online

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game2048.data.online.OnlineRepository
import com.example.game2048.data.online.onlineError
import com.example.game2048.core.GameStatus
import com.example.game2048.ui.game.GameUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class ResultSubmissionState(val busy: Boolean = false, val sent: Boolean = false, val message: String? = null)

class ResultSubmissionViewModel(private val repository: OnlineRepository) : ViewModel() {
    private val mutable = MutableStateFlow(ResultSubmissionState())
    val state = mutable.asStateFlow()

    fun submit(game: GameUiState, player: UUID) {
        if (mutable.value.busy || mutable.value.sent || game.isAnimating) return
        if (game.status != GameStatus.GAME_OVER && game.status != GameStatus.FINISHED) return
        val board = game.board ?: return
        val score = game.score
        val replay = game.replay ?: return
        mutable.value = ResultSubmissionState(busy = true)
        viewModelScope.launch {
            try {
                val rank = repository.submit(board, score, player, replay).currentPlayerEntry
                mutable.value = ResultSubmissionState(sent = true,
                    message = rank?.let { "Result sent. Your rank: #${it.position}. Best: ${it.bestScore}" } ?: "Result sent.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.value = ResultSubmissionState(message = onlineError(e))
            }
        }
    }
}
