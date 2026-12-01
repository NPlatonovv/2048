package com.example.game2048.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.game2048.ui.boardselection.SelectBoardScreen
import com.example.game2048.ui.menu.MainMenuScreen

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.MAIN_MENU.route,
        modifier = modifier
    ) {
        composable(Screen.MAIN_MENU.route) {
            MainMenuScreen(
                canContinue = false,
                onNewGame = {
                    navController.navigate(
                        Screen.SELECT_BOARD.route
                    ) {
                        launchSingleTop = true
                    }
                },
                onContinue = null,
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
                onPlay = null
            )
        }
    }
}