package com.example.game2048.ui.game

sealed interface GameStartupState {

    data object Loading : GameStartupState

    data object Ready : GameStartupState

    data class Error(
        val message: String
    ) : GameStartupState
}