package com.example.game2048.ui.game.dialogs

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.game2048.ui.online.ResultSubmissionState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun PauseDialog(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    GameDialog(
        title = "Paused",
        onDismiss = onResume
    ) {
        DialogButton(
            text = "Resume",
            onClick = onResume,
            primary = true
        )

        DialogButton(
            text = "Restart",
            onClick = onRestart
        )

        DialogButton(
            text = "Main Menu",
            onClick = onMainMenu
        )
    }
}

@Composable
fun RestartConfirmationDialog(
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    GameDialog(
        title = "Restart game?",
        message = "Your current progress will be lost.",
        onDismiss = onCancel
    ) {
        DialogButton(
            text = "Restart",
            onClick = onConfirm,
            primary = true
        )

        DialogButton(
            text = "Cancel",
            onClick = onCancel
        )
    }
}

@Composable
fun ReplaceGameConfirmationDialog(
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    GameDialog(
        title = "Start a new game?",
        message = "Your unfinished game will be replaced.",
        onDismiss = onCancel
    ) {
        DialogButton(
            text = "New Game",
            onClick = onConfirm,
            primary = true
        )

        DialogButton(
            text = "Cancel",
            onClick = onCancel
        )
    }
}

@Composable
fun VictoryDialog(
    score: Long,
    onKeepPlaying: () -> Unit,
    onFinishGame: () -> Unit
) {
    GameDialog(
        title = "You win!",
        message = "You reached 2048!\nScore: $score"
    ) {
        DialogButton(
            text = "Keep Playing",
            onClick = onKeepPlaying,
            primary = true
        )

        DialogButton(
            text = "Finish Game",
            onClick = onFinishGame
        )
    }
}

@Composable
fun GameOverDialog(
    score: Long,
    bestScore: Long,
    onNewGame: () -> Unit,
    onMainMenu: () -> Unit,
    onSendResults: (() -> Unit)? = null,
    resultSubmission: ResultSubmissionState = ResultSubmissionState(),
    resultUnavailableReason: String? = null
) {
    GameDialog(
        title = "Game Over",
        message = "Score: $score\nBest: $bestScore"
    ) {
        DialogButton(
            text = "New Game",
            onClick = onNewGame,
            primary = true,
            enabled = !resultSubmission.busy
        )

        ResultControls(onSendResults, resultSubmission, resultUnavailableReason)

        DialogButton(
            text = "Main Menu",
            onClick = onMainMenu,
            enabled = !resultSubmission.busy
        )
    }
}

@Composable
fun GameFinishedDialog(
    score: Long,
    onNewGame: () -> Unit,
    onMainMenu: () -> Unit,
    onSendResults: (() -> Unit)? = null,
    resultSubmission: ResultSubmissionState = ResultSubmissionState(),
    resultUnavailableReason: String? = null
) {
    GameDialog(
        title = "Game Finished",
        message = "Final score: $score"
    ) {
        ResultControls(onSendResults, resultSubmission, resultUnavailableReason)

        DialogButton(
            text = "New Game",
            onClick = onNewGame,
            primary = true,
            enabled = !resultSubmission.busy
        )

        DialogButton(
            text = "Main Menu",
            onClick = onMainMenu,
            enabled = !resultSubmission.busy
        )
    }
}

@Composable
private fun ResultControls(onSend: (() -> Unit)?, state: ResultSubmissionState, unavailableReason: String?) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    state.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
    if (onSend == null && !state.sent && unavailableReason != null) Text(unavailableReason,
        style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    if (confirming && onSend != null && !state.busy && !state.sent) {
        Text("Send this score to the online leaderboard?", textAlign = TextAlign.Center)
        DialogButton("Confirm Send", onClick = { confirming = false; onSend() }, primary = true)
        DialogButton("Cancel", onClick = { confirming = false })
    } else {
        DialogButton(if (state.busy) "Sending..." else if (state.sent) "Results sent" else "Send Results",
            onClick = { confirming = true }, enabled = onSend != null && !state.busy && !state.sent)
    }
}

@Composable
fun GameErrorDialog(
    message: String,
    onDismiss: () -> Unit
) {
    GameDialog(
        title = "Game Error",
        message = message,
        onDismiss = onDismiss
    ) {
        DialogButton(
            text = "OK",
            onClick = onDismiss,
            primary = true
        )
    }
}

@Composable
private fun GameDialog(
    title: String,
    message: String? = null,
    onDismiss: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = {
            onDismiss?.invoke()
        },
        properties = DialogProperties(
            dismissOnBackPress = onDismiss != null,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment =
                    Alignment.CenterHorizontally,
                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style =
                        MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )

                if (message != null) {
                    Text(
                        text = message,
                        style =
                            MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                }

                content()
            }
        }
    }
}

@Composable
private fun DialogButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean = false,
    enabled: Boolean = true
) {
    if (primary) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text)
        }
    } else {
        FilledTonalButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text)
        }
    }
}