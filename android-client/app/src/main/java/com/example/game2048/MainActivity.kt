package com.example.game2048

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.SideEffect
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

    private fun hideStatusBar() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideStatusBar()
    }

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        hideStatusBar()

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

            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }

            CompositionLocalProvider(
                LocalGameDarkTheme provides darkTheme
            ) {

                Game2048Theme(
                    darkTheme = darkTheme
                ) {

                    Surface(
                        modifier = Modifier
                            .fillMaxSize(),
                        color =
                            MaterialTheme.colorScheme.background
                    ) {
                        Box(Modifier.fillMaxSize().safeDrawingPadding()) {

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
}