package com.example.game2048

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game2048.navigation.AppNavigation
import com.example.game2048.ui.boards.BoardsViewModel
import com.example.game2048.ui.game.GameStartupState
import com.example.game2048.ui.game.GameViewModel
import com.example.game2048.ui.startup.GameStartupScreen
import com.example.game2048.ui.theme.Game2048Theme

class MainActivity : ComponentActivity() {

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val container =
            (application as Game2048Application)
                .container

        setContent {
            Game2048Theme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val boardsViewModel: BoardsViewModel =
                        viewModel {
                            BoardsViewModel(
                                repository = container.boardRepository
                            )
                        }

                    val gameViewModel: GameViewModel =
                        viewModel {
                            GameViewModel(
                                saveCoordinator =
                                    container.gameSaveCoordinator,
                                restoreOnStartup = true
                            )
                        }

                    val startupState by gameViewModel
                        .startupState
                        .collectAsStateWithLifecycle()

                    when (startupState) {
                        GameStartupState.Ready -> {
                            AppNavigation(
                                gameViewModel = gameViewModel,
                                boardsViewModel = boardsViewModel
                            )
                        }

                        else -> {
                            GameStartupScreen(
                                state = startupState,
                                onRetry = gameViewModel::retryStartup,
                                onDiscard = gameViewModel::discardSavedGame
                            )
                        }
                    }
                }
            }
        }
    }
}