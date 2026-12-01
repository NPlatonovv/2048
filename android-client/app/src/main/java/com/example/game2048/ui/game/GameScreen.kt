package com.example.game2048.ui.game

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.game2048.core.Direction
import com.example.game2048.core.GameStatus
import com.example.game2048.ui.game.components.GameBoard
import com.example.game2048.ui.game.components.ScorePanel
import androidx.compose.ui.tooling.preview.Preview
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GameState
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.ui.theme.Game2048Theme

@Composable
fun GameScreen(
    uiState: GameUiState,
    onMove: (Direction) -> Unit,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onKeepPlaying: () -> Unit,
    onFinishGame: () -> Unit,
    onMainMenu: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = uiState.gameState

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

    val active = state.status == GameStatus.ACTIVE
    val darkTheme = isSystemInDarkTheme()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment =
                Alignment.CenterHorizontally,
            verticalArrangement =
                Arrangement.spacedBy(16.dp)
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

                TextButton(onClick = onMainMenu) {
                    Text("Main Menu")
                }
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

            GameBoard(
                state = state,
                darkTheme = darkTheme,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = onUndo,
                    enabled = uiState.canUndo,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Undo")
                }

                FilledTonalButton(
                    onClick = onRestart,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Restart")
                }
            }

            DirectionControls(
                directions = state.board.gridType.directions,
                enabled = active,
                onMove = onMove
            )

            when (state.status) {
                GameStatus.VICTORY -> {
                    Text(
                        text = "You win!",
                        style =
                            MaterialTheme.typography.headlineMedium
                    )

                    Button(
                        onClick = onKeepPlaying,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Keep Playing")
                    }

                    Button(
                        onClick = onFinishGame,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Finish Game")
                    }
                }

                GameStatus.GAME_OVER -> {
                    Text(
                        text = "Game Over",
                        style =
                            MaterialTheme.typography.headlineMedium
                    )
                }

                GameStatus.FINISHED -> {
                    Text(
                        text = "Game Finished",
                        style =
                            MaterialTheme.typography.headlineMedium
                    )
                }

                else -> Unit
            }

            uiState.errorMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error
                )

                TextButton(
                    onClick = onDismissError
                ) {
                    Text("Dismiss")
                }
            }
        }
    }
}

@Composable
private fun DirectionControls(
    directions: List<Direction>,
    enabled: Boolean,
    onMove: (Direction) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        directions.chunked(3).forEach { rowDirections ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp)
            ) {
                rowDirections.forEach { direction ->
                    Button(
                        onClick = {
                            onMove(direction)
                        },
                        enabled = enabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = directionSymbol(direction),
                            style =
                                MaterialTheme.typography.titleLarge,
                            modifier = Modifier
                        )
                    }
                }
            }
        }
    }
}

private fun directionSymbol(
    direction: Direction
): String {
    return when (direction) {
        Direction.UP -> "↑"
        Direction.DOWN -> "↓"
        Direction.LEFT -> "←"
        Direction.RIGHT -> "→"

        Direction.UPPER_LEFT -> "↖"
        Direction.UPPER_RIGHT -> "↗"
        Direction.LOWER_LEFT -> "↙"
        Direction.LOWER_RIGHT -> "↘"
    }
}

@Preview(
    name = "Square Game",
    showBackground = true,
    widthDp = 360,
    heightDp = 800
)
@Composable
private fun SquareGamePreview() {
    val board = StandardBoard.SQUARE_4

    val state = GameState(
        board.definition,
        mapOf(
            CellPosition(0, 0) to 64L,
            CellPosition(1, 0) to 8L,
            CellPosition(2, 0) to 2L,
            CellPosition(0, 1) to 16L,
            CellPosition(1, 1) to 4L,
            CellPosition(0, 2) to 8L,
            CellPosition(1, 2) to 2L,
            CellPosition(2, 2) to 4L,
            CellPosition(0, 3) to 2L
        ),
        124L,
        false,
        GameStatus.ACTIVE
    )

    Game2048Theme(darkTheme = false) {
        GameScreen(
            uiState = GameUiState(
                board = board,
                gameState = state,
                canUndo = true,
                bestScore = 256L
            ),
            onMove = {},
            onUndo = {},
            onRestart = {},
            onKeepPlaying = {},
            onFinishGame = {},
            onMainMenu = {},
            onDismissError = {}
        )
    }
}

@Preview(
    name = "Hexagonal Game",
    showBackground = true,
    widthDp = 360,
    heightDp = 800
)
@Composable
private fun HexagonalGamePreview() {
    val board = StandardBoard.HEX_7

    val state = GameState(
        board.definition,
        mapOf(
            CellPosition(0, 0) to 16L,
            CellPosition(1, 0) to 4L,
            CellPosition(1, -1) to 8L,
            CellPosition(0, -1) to 2L,
            CellPosition(-1, 1) to 2L
        ),
        48L,
        false,
        GameStatus.ACTIVE
    )

    Game2048Theme(darkTheme = false) {
        GameScreen(
            uiState = GameUiState(
                board = board,
                gameState = state,
                canUndo = true,
                bestScore = 64L
            ),
            onMove = {},
            onUndo = {},
            onRestart = {},
            onKeepPlaying = {},
            onFinishGame = {},
            onMainMenu = {},
            onDismissError = {}
        )
    }
}