package com.example.game2048

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.game2048.ui.menu.MainMenuScreen
import com.example.game2048.ui.theme.Game2048Theme
import androidx.compose.ui.tooling.preview.Preview

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            Game2048Theme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainMenuScreen(
                        canContinue = false,
                        onNewGame = null,
                        onContinue = null,
                        onBoards = null,
                        onLeaderboard = null,
                        onSettings = null,
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing
                        )
                    )
                }
            }
        }
    }
}

@Preview(
    name = "Light Theme",
    showBackground = true
)
@Composable
private fun MainMenuLightPreview() {
    Game2048Theme(darkTheme = false) {
        MainMenuScreen(
            canContinue = false,
            onNewGame = {},
            onContinue = {},
            onBoards = {},
            onLeaderboard = {},
            onSettings = {}
        )
    }
}

@Preview(
    name = "Dark Theme",
    showBackground = true
)
@Composable
private fun MainMenuDarkPreview() {
    Game2048Theme(darkTheme = true) {
        MainMenuScreen(
            canContinue = false,
            onNewGame = {},
            onContinue = {},
            onBoards = {},
            onLeaderboard = {},
            onSettings = {}
        )
    }
}