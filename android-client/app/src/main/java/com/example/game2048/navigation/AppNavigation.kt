package com.example.game2048.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.ui.boardselection.SelectBoardScreen
import com.example.game2048.ui.boards.BoardsScreen
import com.example.game2048.ui.boards.BoardsViewModel
import com.example.game2048.ui.game.GameScreen
import com.example.game2048.ui.game.GameViewModel
import com.example.game2048.ui.game.dialogs.ReplaceGameConfirmationDialog
import com.example.game2048.ui.menu.MainMenuScreen

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    gameViewModel: GameViewModel = viewModel(),
    boardsViewModel: BoardsViewModel = viewModel()
) {
    val navController = rememberNavController()

    val uiState by gameViewModel.uiState
        .collectAsStateWithLifecycle()

    val startGame: (StandardBoard) -> Unit = { board ->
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
                    gameViewModel.resumeGame()

                    navController.navigate(
                        Screen.GAME.route
                    ) {
                        launchSingleTop = true
                    }
                },
                onBoards = {
                    navController.navigate(
                        Screen.BOARDS.route
                    ) {
                        launchSingleTop = true
                    }
                },
                onLeaderboard = null,
                onSettings = null
            )
        }

        composable(Screen.SELECT_BOARD.route) {
            var pendingBoardId by rememberSaveable {
                mutableStateOf<String?>(null)
            }

            SelectBoardScreen(
                onBack = {
                    navController.popBackStack()
                },
                onPlay = { board ->
                    if (gameViewModel.uiState.value.canContinue) {
                        pendingBoardId = board.id
                    } else {
                        startGame(board)
                    }
                }
            )

            val pendingBoard = pendingBoardId?.let {
                StandardBoard.findById(it)
            }

            if (pendingBoard != null) {
                ReplaceGameConfirmationDialog(
                    onConfirm = {
                        pendingBoardId = null
                        startGame(pendingBoard)
                    },
                    onCancel = {
                        pendingBoardId = null
                    }
                )
            }
        }

        composable(Screen.GAME.route) {
            GameScreen(
                uiState = uiState,
                onMove = gameViewModel::move,
                onUndo = gameViewModel::undo,
                onPause = gameViewModel::pauseGame,
                onResume = gameViewModel::resumeGame,
                onRestart = gameViewModel::restartGame,
                onKeepPlaying = gameViewModel::keepPlaying,
                onFinishGame = gameViewModel::finishGame,
                onDismissError = gameViewModel::dismissError,
                onAnimationFinished =
                    gameViewModel::completeAnimation,
                onNewGame = {
                    navController.navigate(
                        Screen.SELECT_BOARD.route
                    ) {
                        popUpTo(Screen.MAIN_MENU.route) {
                            inclusive = false
                        }

                        launchSingleTop = true
                    }
                },
                onMainMenu = {
                    navController.popBackStack(
                        Screen.MAIN_MENU.route,
                        inclusive = false
                    )
                }
            )
        }

        composable(Screen.BOARDS.route) {
            val boardsUiState by boardsViewModel.uiState
                .collectAsStateWithLifecycle()

            BoardsScreen(
                uiState = boardsUiState,
                onTabSelected = boardsViewModel::selectTab,
                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}