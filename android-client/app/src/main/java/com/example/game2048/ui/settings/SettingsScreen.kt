package com.example.game2048.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.game2048.domain.settings.ThemeMode
import com.example.game2048.data.auth.SessionManager
import com.example.game2048.data.auth.SessionState
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    enableGoogleSignIn: Boolean = false,
    sessionManager: SessionManager? = null,
    accountViewModel: SettingsViewModel? = null
) {

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {

        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxSize()
                .verticalScroll(
                    rememberScrollState()
                )
                .padding(16.dp),
            verticalArrangement =
                Arrangement.spacedBy(16.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment =
                    Alignment.CenterVertically,
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp)
            ) {

                TextButton(
                    onClick = onBack
                ) {
                    Text("Back")
                }

                Text(
                    text = "Settings",
                    style =
                        MaterialTheme.typography.headlineMedium
                )
            }

            Text(
                text = "Appearance",
                style =
                    MaterialTheme.typography.titleMedium,
                color =
                    MaterialTheme.colorScheme.primary
            )

            OutlinedCard(
                modifier = Modifier.fillMaxWidth()
            ) {

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {

                    Text(
                        text = "Theme",
                        style =
                            MaterialTheme.typography.titleMedium
                    )

                    when {

                        uiState.isLoading -> {

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment =
                                    Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        uiState.loadError != null -> {

                            Text(
                                text = uiState.loadError,
                                color =
                                    MaterialTheme.colorScheme.error
                            )

                            Button(
                                onClick = onRetry
                            ) {
                                Text("Retry")
                            }
                        }

                        else -> {

                            Column(
                                modifier =
                                    Modifier.selectableGroup()
                            ) {

                                ThemeMode.entries.forEach { mode ->

                                    ThemeOption(
                                        mode = mode,
                                        selected =
                                            uiState.themeMode == mode,
                                        enabled =
                                            uiState.canChangeTheme,
                                        onClick = {
                                            onThemeModeChanged(mode)
                                        }
                                    )
                                }
                            }

                            Text(
                                text =
                                    "Choose your preferred appearance.",
                                style =
                                    MaterialTheme.typography.bodySmall,
                                color =
                                    MaterialTheme.colorScheme
                                        .onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Text(
                text = "Account",
                style =
                    MaterialTheme.typography.titleMedium,
                color =
                    MaterialTheme.colorScheme.primary
            )

            AccountSettingsCard(enableGoogleSignIn = enableGoogleSignIn, sessionManager = sessionManager, accountViewModel = accountViewModel)
        }
    }

    uiState.errorMessage?.let { message ->

        AlertDialog(
            onDismissRequest = onDismissError,
            title = {
                Text("Settings error")
            },
            text = {
                Text(message)
            },
            confirmButton = {

                TextButton(
                    onClick = onDismissError
                ) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun ThemeOption(
    mode: ThemeMode,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {

    val label = when (mode) {
        ThemeMode.SYSTEM -> "System"
        ThemeMode.LIGHT -> "Light"
        ThemeMode.DARK -> "Dark"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme_${mode.name.lowercase()}")
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(
                vertical = 14.dp
            ),
        verticalAlignment =
            Alignment.CenterVertically,
        horizontalArrangement =
            Arrangement.spacedBy(12.dp)
    ) {

        RadioButton(
            selected = selected,
            enabled = enabled,
            onClick = null
        )

        Text(
            text = label,
            style =
                MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun AccountSettingsCard(
    modifier: Modifier = Modifier,
    enableGoogleSignIn: Boolean = false,
    sessionManager: SessionManager? = null,
    accountViewModel: SettingsViewModel? = null
) {
    val sessionState = if (sessionManager != null) {
        val state by sessionManager.state.collectAsStateWithLifecycle()
        state
    } else SessionState.SignedOut()
    val nickname = (sessionState as? SessionState.SignedIn)?.session?.nickname

    OutlinedCard(
        modifier = modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement =
                Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = "Google Account",
                style =
                    MaterialTheme.typography.titleMedium
            )

            Text(
                text = when (sessionState) {
                    SessionState.Loading -> "Restoring session..."
                    is SessionState.SignedIn -> "Signed in"
                    is SessionState.SignedOut -> "Not signed in"
                },
                color =
                    MaterialTheme.colorScheme
                        .onSurfaceVariant
            )

            if (sessionState is SessionState.SignedOut && sessionState.storageError) {
                Text("Could not restore saved session. Please sign in again.")
            }

            if (enableGoogleSignIn && accountViewModel != null) {
                GoogleSignInCard(sessionState, accountViewModel)
            } else {
                Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                    Text("Sign in with Google")
                }
            }

            HorizontalDivider()

            Text(
                text = "Nickname",
                style =
                    MaterialTheme.typography.titleMedium
            )

            Text(
                text = nickname ?: "Not set",
                color =
                    MaterialTheme.colorScheme
                        .onSurfaceVariant
            )

            NicknameButton(sessionState, accountViewModel)

            Text(
                text = if (nickname == null) "Sign in to manage your profile." else "Manage your profile and session.",
                style =
                    MaterialTheme.typography.bodySmall,
                color =
                    MaterialTheme.colorScheme
                        .onSurfaceVariant
            )
        }
    }
}