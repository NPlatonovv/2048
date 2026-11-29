package com.example.game2048.ui.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun MainMenuScreen(
    canContinue: Boolean,
    onNewGame: (() -> Unit)?,
    onContinue: (() -> Unit)?,
    onBoards: (() -> Unit)?,
    onLeaderboard: (() -> Unit)?,
    onSettings: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "2048",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Merge. Think. Repeat.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MenuButton(
                    text = "New Game",
                    primary = true,
                    onClick = onNewGame
                )

                MenuButton(
                    text = "Continue",
                    enabled = canContinue,
                    onClick = onContinue
                )

                MenuButton(
                    text = "Boards",
                    onClick = onBoards
                )

                MenuButton(
                    text = "Leaderboard",
                    onClick = onLeaderboard
                )

                MenuButton(
                    text = "Settings",
                    onClick = onSettings
                )
            }
        }
    }
}

@Composable
private fun MenuButton(
    text: String,
    onClick: (() -> Unit)?,
    enabled: Boolean = true,
    primary: Boolean = false
) {
    val modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)

    val shape = RoundedCornerShape(14.dp)
    val isEnabled = enabled && onClick != null

    if (primary) {
        Button(
            onClick = { onClick?.invoke() },
            modifier = modifier,
            enabled = isEnabled,
            shape = shape
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge
            )
        }
    } else {
        FilledTonalButton(
            onClick = { onClick?.invoke() },
            modifier = modifier,
            enabled = isEnabled,
            shape = shape
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}