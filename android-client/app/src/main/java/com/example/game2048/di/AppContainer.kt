package com.example.game2048.di

import android.content.Context
import com.example.game2048.data.board.RoomBoardRepository
import com.example.game2048.data.game.GameSaveCoordinator
import com.example.game2048.data.game.RoomSavedGameRepository
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.domain.board.BoardRepository
import com.example.game2048.domain.game.SavedGameRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(
    context: Context
) {

    private val applicationContext =
        context.applicationContext

    private val applicationScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default
    )

    val database: GameDatabase by lazy {
        GameDatabase.getInstance(
            applicationContext
        )
    }

    val boardRepository: BoardRepository by lazy {
        RoomBoardRepository(
            database = database
        )
    }

    val savedGameRepository: SavedGameRepository by lazy {
        RoomSavedGameRepository(
            dao = database.savedGameDao()
        )
    }

    val gameSaveCoordinator: GameSaveCoordinator by lazy {
        GameSaveCoordinator(
            repository = savedGameRepository,
            scope = applicationScope
        )
    }
}