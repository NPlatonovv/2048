package com.example.game2048

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game2048.navigation.AppNavigation
import com.example.game2048.ui.boards.BoardsViewModel
import com.example.game2048.ui.game.GameStartupState
import com.example.game2048.ui.game.GameViewModel
import com.example.game2048.ui.settings.SettingsViewModel
import com.example.game2048.ui.startup.GameStartupScreen
import com.example.game2048.ui.theme.Game2048Theme
import com.example.game2048.ui.theme.LocalGameDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val container =
            (application as Game2048Application)
                .container

        val sessionManager = container.sessionManager

        setContent {

            val settingsViewModel: SettingsViewModel =
                viewModel {
                    SettingsViewModel(
                        repository =
                            container.settingsRepository,
                        sessions = sessionManager,
                        profile = { container.profileRepository }
                    )
                }

            val settingsUiState by settingsViewModel
                .uiState
                .collectAsStateWithLifecycle()

            var initialSettingsLoaded by rememberSaveable {
                mutableStateOf(false)
            }

            LaunchedEffect(settingsUiState.isLoading) {

                if (!settingsUiState.isLoading) {
                    initialSettingsLoaded = true
                }
            }

            val darkTheme =
                settingsUiState.themeMode.resolveDarkTheme(
                    systemDarkTheme = isSystemInDarkTheme()
                )

            CompositionLocalProvider(
                LocalGameDarkTheme provides darkTheme
            ) {

                Game2048Theme(
                    darkTheme = darkTheme
                ) {

                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding(),
                        color =
                            MaterialTheme.colorScheme.background
                    ) {

                        val boardsViewModel: BoardsViewModel =
                            viewModel {

                                BoardsViewModel(
                                    repository =
                                        container.boardRepository,
                                    online = container.onlineRepository,
                                    sessions = sessionManager
                                )
                            }

                        val gameViewModel: GameViewModel =
                            viewModel {

                                GameViewModel(
                                    saveCoordinator =
                                        container.gameSaveCoordinator,
                                    restoreOnStartup = true,
                                    recordReplays = true
                                )
                            }

                        val startupState by gameViewModel
                            .startupState
                            .collectAsStateWithLifecycle()

                        when {

                            !initialSettingsLoaded -> {

                                Box(
                                    modifier =
                                        Modifier.fillMaxSize(),
                                    contentAlignment =
                                        Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }

                            startupState ==
                                    GameStartupState.Ready -> {

                                AppNavigation(
                                    gameViewModel =
                                        gameViewModel,
                                    boardsViewModel =
                                        boardsViewModel,
                                    settingsViewModel =
                                        settingsViewModel,
                                    sessionManager = sessionManager,
                                    onlineRepository = container.onlineRepository
                                )
                            }

                            else -> {

                                GameStartupScreen(
                                    state = startupState,
                                    onRetry =
                                        gameViewModel::retryStartup,
                                    onDiscard =
                                        gameViewModel::discardSavedGame
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}