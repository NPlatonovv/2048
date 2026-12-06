package com.example.game2048.ui.startup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game2048.ui.game.GameStartupState

@Composable
fun GameStartupScreen(
    state: GameStartupState,
    onRetry: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDiscardConfirmation by rememberSaveable {
        mutableStateOf(false)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = "2048",
                style = MaterialTheme.typography.displayLarge
            )

            when (state) {
                GameStartupState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.testTag(
                            "startup_loading"
                        )
                    )

                    Text(
                        text = "Loading...",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                is GameStartupState.Error -> {
                    Text(
                        text = "Saved game error",
                        style = MaterialTheme.typography.headlineSmall
                    )

                    Text(
                        text = state.message,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Retry")
                    }

                    OutlinedButton(
                        onClick = {
                            showDiscardConfirmation = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Discard Saved Game",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                GameStartupState.Ready -> Unit
            }
        }
    }

    if (
        showDiscardConfirmation &&
        state is GameStartupState.Error
    ) {
        AlertDialog(
            onDismissRequest = {
                showDiscardConfirmation = false
            },
            title = {
                Text("Discard saved game?")
            },
            text = {
                Text(
                    "The saved game and its Undo state " +
                            "will be permanently deleted."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirmation = false
                        onDiscard()
                    },
                    modifier = Modifier.testTag(
                        "confirm_discard_saved_game"
                    )
                ) {
                    Text(
                        text = "Discard",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirmation = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}