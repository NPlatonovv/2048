package com.example.game2048.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.game2048.ui.boardselection.SelectBoardScreen
import com.example.game2048.ui.game.GameScreen
import com.example.game2048.ui.game.GameViewModel
import com.example.game2048.ui.menu.MainMenuScreen

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    gameViewModel: GameViewModel = viewModel()
) {
    val navController = rememberNavController()

    val uiState by gameViewModel.uiState
        .collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Screen.MAIN_MENU.route,
        modifier = modifier
    ) {
        composable(Screen.MAIN_MENU.route) {
            MainMenuScreen(
                canContinue = uiState.canContinue,
                onNewGame = {
                    navController.navigate(
                        Screen.SELECT_BOARD.route
                    ) {
                        launchSingleTop = true
                    }
                },
                onContinue = {
                    navController.navigate(
                        Screen.GAME.route
                    ) {
                        launchSingleTop = true
                    }
                },
                onBoards = null,
                onLeaderboard = null,
                onSettings = null
            )
        }

        composable(Screen.SELECT_BOARD.route) {
            SelectBoardScreen(
                onBack = {
                    navController.popBackStack()
                },
                onPlay = { board ->
                    gameViewModel.startNewGame(board)

                    navController.navigate(
                        Screen.GAME.route
                    ) {
                        popUpTo(Screen.MAIN_MENU.route) {
                            inclusive = false
                        }

                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.GAME.route) {
            GameScreen(
                uiState = uiState,
                onMove = gameViewModel::move,
                onUndo = gameViewModel::undo,
                onRestart = gameViewModel::restartGame,
                onKeepPlaying = gameViewModel::keepPlaying,
                onFinishGame = gameViewModel::finishGame,
                onDismissError = gameViewModel::dismissError,
                onMainMenu = {
                    navController.popBackStack(
                        Screen.MAIN_MENU.route,
                        inclusive = false
                    )
                }
            )
        }
    }
}