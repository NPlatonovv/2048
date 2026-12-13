package com.example.game2048.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.game2048.core.Direction
import com.example.game2048.core.GameStatus
import com.example.game2048.ui.game.components.GameBoard
import com.example.game2048.ui.game.components.ScorePanel
import com.example.game2048.ui.game.dialogs.GameErrorDialog
import com.example.game2048.ui.game.dialogs.GameFinishedDialog
import com.example.game2048.ui.game.dialogs.GameOverDialog
import com.example.game2048.ui.game.dialogs.PauseDialog
import com.example.game2048.ui.game.dialogs.RestartConfirmationDialog
import com.example.game2048.ui.game.dialogs.VictoryDialog
import com.example.game2048.ui.game.input.swipeGesture
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.example.game2048.ui.game.animation.MoveAnimation
import androidx.compose.ui.platform.testTag
import com.example.game2048.ui.theme.LocalGameDarkTheme
import com.example.game2048.ui.online.ResultSubmissionState

@Composable
fun GameScreen(
    uiState: GameUiState,
    onMove: (Direction) -> Unit,
    onUndo: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNewGame: () -> Unit,
    onKeepPlaying: () -> Unit,
    onFinishGame: () -> Unit,
    onMainMenu: () -> Unit,
    onDismissError: () -> Unit,
    onAnimationFinished: (MoveAnimation) -> Unit,
    modifier: Modifier = Modifier,
    onSendResults: (() -> Unit)? = null,
    resultSubmission: ResultSubmissionState = ResultSubmissionState(),
    resultUnavailableReason: String? = null
) {
    val state = uiState.gameState

    var showRestartConfirmation by rememberSaveable {
        mutableStateOf(false)
    }

    if (state == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment =
                    Alignment.CenterHorizontally
            ) {
                Text("No active game")

                TextButton(onClick = onMainMenu) {
                    Text("Main Menu")
                }
            }
        }

        return
    }

    val darkTheme =
        LocalGameDarkTheme.current
            ?: isSystemInDarkTheme()

    val animation = uiState.animation

    val animationProgress = remember(animation) {
        Animatable(
            if (animation == null) 1f else 0f
        )
    }

    val currentOnAnimationFinished by rememberUpdatedState(
        onAnimationFinished
    )

    LaunchedEffect(animation) {
        if (animation != null) {
            animationProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 220,
                    easing = LinearEasing
                )
            )

            currentOnAnimationFinished(animation)
        }
    }

    BackHandler(
        enabled = true
    ) {
        when {
            uiState.isAnimating || resultSubmission.busy ->
                Unit

            uiState.errorMessage != null ->
                onDismissError()

            showRestartConfirmation ->
                showRestartConfirmation = false

            uiState.isPaused ->
                onResume()

            state.status == GameStatus.ACTIVE ->
                onPause()

            state.status == GameStatus.VICTORY ->
                Unit

            else ->
                onMainMenu()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment =
                Alignment.CenterHorizontally,
            verticalArrangement =
                Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween,
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                Text(
                    text = "2048",
                    style =
                        MaterialTheme.typography.headlineMedium,
                    color =
                        MaterialTheme.colorScheme.primary
                )

                PauseButton(
                    enabled = uiState.canMove,
                    onClick = onPause
                )
            }

            ScorePanel(
                score = uiState.score,
                bestScore = uiState.bestScore
            )

            Text(
                text = uiState.board?.title ?: "Game",
                style = MaterialTheme.typography.titleMedium,
                color =
                    MaterialTheme.colorScheme.onSurfaceVariant
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val boardSize = minOf(
                    maxWidth,
                    maxHeight
                )

                if (boardSize > 0.dp) {
                    GameBoard(
                        state = state,
                        darkTheme = darkTheme,
                        modifier = Modifier
                            .size(boardSize)
                            .testTag("game_board")
                            .swipeGesture(
                                gridType = state.board.gridType,
                                enabled = uiState.canMove,
                                onSwipe = onMove
                            ),
                        animation = animation,
                        animationProgress = animationProgress.value
                    )
                }
            }

            FilledTonalButton(
                onClick = onUndo,
                enabled = uiState.canMove &&
                        uiState.canUndo,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Undo")
            }

            Text(
                text = "Swipe to move tiles",
                style = MaterialTheme.typography.bodySmall,
                color =
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    when {
        uiState.isAnimating -> Unit

        uiState.errorMessage != null -> {
            GameErrorDialog(
                message = uiState.errorMessage,
                onDismiss = onDismissError
            )
        }

        uiState.isPaused && showRestartConfirmation -> {
            RestartConfirmationDialog(
                onConfirm = {
                    showRestartConfirmation = false
                    onRestart()
                },
                onCancel = {
                    showRestartConfirmation = false
                }
            )
        }

        uiState.isPaused -> {
            PauseDialog(
                onResume = onResume,
                onRestart = {
                    showRestartConfirmation = true
                },
                onMainMenu = onMainMenu
            )
        }

        state.status == GameStatus.VICTORY -> {
            VictoryDialog(
                score = uiState.score,
                onKeepPlaying = onKeepPlaying,
                onFinishGame = onFinishGame
            )
        }

        state.status == GameStatus.GAME_OVER -> {
            GameOverDialog(
                score = uiState.score,
                bestScore = uiState.bestScore,
                onNewGame = onNewGame,
                onMainMenu = onMainMenu,
                onSendResults = onSendResults,
                resultSubmission = resultSubmission,
                resultUnavailableReason = resultUnavailableReason
            )
        }

        state.status == GameStatus.FINISHED -> {
            GameFinishedDialog(
                score = uiState.score,
                onNewGame = onNewGame,
                onMainMenu = onMainMenu,
                onSendResults = onSendResults,
                resultSubmission = resultSubmission,
                resultUnavailableReason = resultUnavailableReason
            )
        }
    }
}

@Composable
private fun PauseButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val iconColor =
        MaterialTheme.colorScheme.onSecondaryContainer

    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(48.dp)
            .semantics {
                contentDescription = "Pause"
            }
    ) {
        Canvas(
            modifier = Modifier.size(22.dp)
        ) {
            val barWidth = size.width * 0.25f
            val barHeight = size.height * 0.82f

            val top = (size.height - barHeight) / 2f

            val color = if (enabled) {
                iconColor
            } else {
                iconColor.copy(alpha = 0.38f)
            }

            drawRoundRect(
                color = color,
                topLeft = Offset(
                    size.width * 0.18f,
                    top
                ),
                size = Size(
                    barWidth,
                    barHeight
                ),
                cornerRadius = CornerRadius(
                    barWidth * 0.25f
                )
            )

            drawRoundRect(
                color = color,
                topLeft = Offset(
                    size.width * 0.57f,
                    top
                ),
                size = Size(
                    barWidth,
                    barHeight
                ),
                cornerRadius = CornerRadius(
                    barWidth * 0.25f
                )
            )
        }
    }
}