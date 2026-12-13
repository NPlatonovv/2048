package com.example.game2048.navigation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.example.game2048.data.auth.SessionState
import com.example.game2048.data.online.OnlineRepository
import com.example.game2048.data.online.sameGeometry
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.ui.online.LeaderboardScreen
import com.example.game2048.ui.online.LeaderboardViewModel
import com.example.game2048.ui.online.ResultSubmissionState
import com.example.game2048.ui.online.ResultSubmissionViewModel
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.game2048.domain.board.PlayableBoard
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.ui.boardeditor.BoardEditorScreen
import com.example.game2048.ui.boardeditor.BoardEditorViewModel
import com.example.game2048.ui.boardselection.SelectBoardScreen
import com.example.game2048.ui.boards.BoardsScreen
import com.example.game2048.ui.boards.BoardsTab
import com.example.game2048.ui.boards.BoardsViewModel
import com.example.game2048.ui.boards.components.DeleteBoardDialog
import com.example.game2048.ui.game.GameScreen
import com.example.game2048.ui.game.GameViewModel
import com.example.game2048.ui.game.dialogs.ReplaceGameConfirmationDialog
import com.example.game2048.ui.menu.MainMenuScreen
import com.example.game2048.data.auth.SessionManager
import com.example.game2048.ui.settings.SettingsScreen
import com.example.game2048.ui.settings.SettingsViewModel

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    gameViewModel: GameViewModel = viewModel(),
    boardsViewModel: BoardsViewModel = viewModel(),
    settingsViewModel: SettingsViewModel? = null,
    sessionManager: SessionManager? = null,
    onlineRepository: OnlineRepository? = null
) {
    val navController = rememberNavController()
    val sessionState = sessionManager?.state?.collectAsStateWithLifecycle()?.value
    val playerId = (sessionState as? SessionState.SignedIn)?.session?.playerId
    val openRanking: (String?) -> Unit = { id ->
        navController.navigate(if (id == null) "leaderboard" else "leaderboard?boardId=${android.net.Uri.encode(id)}")
    }

    val uiState by gameViewModel.uiState
        .collectAsStateWithLifecycle()

    val boardsUiState by boardsViewModel.uiState
        .collectAsStateWithLifecycle()

    val startGame: (PlayableBoard) -> Unit = { board ->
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
                onLeaderboard = if (onlineRepository != null) ({ openRanking(null) }) else null,
                onSettings = if (settingsViewModel != null) {
                    {
                        navController.navigate(
                            Screen.SETTINGS.route
                        ) {
                            launchSingleTop = true
                        }
                    }
                } else {
                    null
                }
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
                customBoards = boardsUiState.playableCustomBoards,
                onPlay = { board ->
                    if (gameViewModel.uiState.value.canContinue) {
                        pendingBoardId = board.id
                    } else {
                        startGame(board)
                    }
                }
            )

            val pendingBoard: PlayableBoard? =
                pendingBoardId?.let { id ->
                    StandardBoard.findById(id)
                        ?: boardsUiState.playableCustomBoards.firstOrNull {
                            it.id == id
                        }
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

        composable(Screen.GAME.route) { entry ->
            val resultVm = onlineRepository?.let { remote ->
                viewModel<ResultSubmissionViewModel>(viewModelStoreOwner = entry) { ResultSubmissionViewModel(remote) }
            }
            val result = resultVm?.state?.collectAsStateWithLifecycle()?.value ?: ResultSubmissionState()
            val gameBoard = uiState.board
            val eligible = gameBoard != null && (StandardBoard.findById(gameBoard.id)?.let { sameGeometry(it, gameBoard) } == true ||
                boardsUiState.playableCustomBoards.any { it.status == BoardStatus.PUBLISHED && sameGeometry(it, gameBoard) })
            GameScreen(
                resultSubmission = result,
                resultUnavailableReason = if (onlineRepository == null) null else when {
                    playerId == null -> "Sign in to send results."
                    !eligible -> "Only standard and published boards accept scores."
                    uiState.replay == null -> "This game has no complete replay. Start a new game to submit online."
                    else -> null
                },
                onSendResults = if (playerId != null && resultVm != null && eligible && uiState.replay != null) ({ resultVm.submit(gameViewModel.uiState.value, playerId) }) else null,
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

        composable(Screen.LEADERBOARD.route, arguments = listOf(navArgument("boardId") {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        })) { entry ->
            if (onlineRepository != null) {
                val model: LeaderboardViewModel = viewModel(viewModelStoreOwner = entry) { LeaderboardViewModel(onlineRepository) }
                val boardOptions = StandardBoard.entries +
                    (boardsUiState.playableCustomBoards.filter { it.status != BoardStatus.DRAFT } + boardsUiState.browseBoards).distinctBy { it.id }
                LeaderboardScreen(boardOptions, entry.arguments?.getString("boardId"), playerId, model) { navController.popBackStack() }
            }
        }

        composable(Screen.BOARDS.route) {
            LaunchedEffect(playerId) { boardsViewModel.refreshMyBoards() }
            LaunchedEffect(Unit) { boardsViewModel.selectTab(boardsUiState.selectedTab) }
            var pendingPlayBoardId by rememberSaveable {
                mutableStateOf<String?>(null)
            }

            val deletionState by boardsViewModel.deletionState
                .collectAsStateWithLifecycle()

            BoardsScreen(
                uiState = boardsUiState,
                onTabSelected = boardsViewModel::selectTab,
                onBack = {
                    navController.popBackStack()
                },
                onCreateBoard = {
                    navController.navigate(
                        Screen.BOARD_EDITOR.route
                    ) {
                        launchSingleTop = true
                    }
                },
                onPlay = { board ->
                    if (gameViewModel.uiState.value.canContinue) {
                        pendingPlayBoardId = board.id
                    } else {
                        startGame(board)
                    }
                },
                onEdit = { board ->
                    if (board.isEditable) {
                        navController.navigate(
                            "edit_board/${board.id}"
                        ) {
                            launchSingleTop = true
                        }
                    }
                },
                onDelete = boardsViewModel::requestDelete,
                onPublish = if (onlineRepository != null) boardsViewModel::publish else null,
                onHide = if (onlineRepository != null) boardsViewModel::hide else null,
                onSync = boardsViewModel::refreshMyBoards,
                onSearch = boardsViewModel::searchBoards,
                onLoadMore = boardsViewModel::loadMore,
                onDownload = boardsViewModel::download,
                onRemoveDownload = boardsViewModel::removeDownload,
                onLeaderboard = if (onlineRepository != null) ({ openRanking(it.id) }) else null,
                onDismissOnlineMessage = boardsViewModel::dismissOnlineMessage
            )

            val pendingPlayBoard =
                pendingPlayBoardId?.let { id ->
                    boardsUiState.playableCustomBoards.firstOrNull {
                        it.id == id
                    }
                }

            if (pendingPlayBoard != null) {
                ReplaceGameConfirmationDialog(
                    onConfirm = {
                        pendingPlayBoardId = null
                        startGame(pendingPlayBoard)
                    },
                    onCancel = {
                        pendingPlayBoardId = null
                    }
                )
            }

            val pendingBoard =
                deletionState.pendingBoard

            if (pendingBoard != null) {
                DeleteBoardDialog(
                    boardName = pendingBoard.title,
                    isDeleting = deletionState.isDeleting,
                    onConfirm =
                        boardsViewModel::confirmDelete,
                    onCancel =
                        boardsViewModel::cancelDelete
                )
            }

            val errorMessage =
                deletionState.errorMessage

            if (errorMessage != null) {
                AlertDialog(
                    onDismissRequest =
                        boardsViewModel::dismissDeletionError,
                    title = {
                        Text("Unable to delete board")
                    },
                    text = {
                        Text(errorMessage)
                    },
                    confirmButton = {
                        TextButton(
                            onClick =
                                boardsViewModel::dismissDeletionError
                        ) {
                            Text("OK")
                        }
                    }
                )
            }
        }

        composable(Screen.BOARD_EDITOR.route) { entry ->

            val editorViewModel: BoardEditorViewModel =
                viewModel(
                    viewModelStoreOwner = entry
                ) {
                    BoardEditorViewModel(
                        repository =
                            boardsViewModel.repository
                    )
                }

            BoardEditorDestination(
                editorViewModel = editorViewModel,
                onSaved = {
                    boardsViewModel.selectTab(
                        BoardsTab.MY_BOARDS
                    )

                    navController.popBackStack()
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.EDIT_BOARD.route,
            arguments = listOf(
                navArgument("boardId") {
                    type = NavType.StringType
                }
            )
        ) { entry ->

            val boardId = requireNotNull(
                entry.arguments?.getString("boardId")
            )

            val editorViewModel: BoardEditorViewModel =
                viewModel(
                    viewModelStoreOwner = entry
                ) {
                    BoardEditorViewModel(
                        repository =
                            boardsViewModel.repository,
                        draftId = boardId
                    )
                }

            BoardEditorDestination(
                editorViewModel = editorViewModel,
                onSaved = {
                    boardsViewModel.selectTab(
                        BoardsTab.MY_BOARDS
                    )

                    navController.popBackStack()
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.SETTINGS.route) {

            val settingsVm = requireNotNull(
                settingsViewModel
            )

            val settingsUiState by settingsVm.uiState
                .collectAsStateWithLifecycle()

            SettingsScreen(
                uiState = settingsUiState,
                onThemeModeChanged =
                    settingsVm::setThemeMode,
                onBack = {
                    navController.popBackStack()
                },
                onRetry =
                    settingsVm::retryLoading,
                onDismissError =
                    settingsVm::dismissError,
                enableGoogleSignIn = true,
                sessionManager = sessionManager,
                accountViewModel = settingsVm
            )
        }
    }
}

@Composable
private fun BoardEditorDestination(
    editorViewModel: BoardEditorViewModel,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val editorUiState by editorViewModel.uiState
        .collectAsStateWithLifecycle()

    LaunchedEffect(editorUiState.isSaved) {
        if (editorUiState.isSaved) {
            onSaved()
        }
    }

    BoardEditorScreen(
        uiState = editorUiState,
        onNameChanged =
            editorViewModel::updateName,
        onCellClick =
            editorViewModel::toggleCell,
        onClear =
            editorViewModel::clearBoard,
        onReset =
            editorViewModel::resetBoard,
        onSave =
            editorViewModel::saveDraft,
        onDismissError =
            editorViewModel::dismissError,
        onGridTypeChanged =
            editorViewModel::selectGridType,
        onPresetSelected = editorViewModel::applyPreset,
        onBack = onBack
    )
}