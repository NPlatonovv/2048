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
import androidx.compose.ui.Modifier
import com.example.game2048.navigation.AppNavigation
import com.example.game2048.ui.theme.Game2048Theme
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game2048.ui.boards.BoardsViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val boardRepository =
            (application as Game2048Application)
                .container
                .boardRepository

        setContent {
            Game2048Theme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val boardsViewModel: BoardsViewModel =
                        viewModel {
                            BoardsViewModel(
                                repository = boardRepository
                            )
                        }

                    AppNavigation(
                        boardsViewModel = boardsViewModel,
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing
                        )
                    )
                }
            }
        }
    }
}