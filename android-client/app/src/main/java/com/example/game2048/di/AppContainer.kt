package com.example.game2048.di

import android.content.Context
import com.example.game2048.data.board.RoomBoardRepository
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.domain.board.BoardRepository

class AppContainer(
    context: Context
) {

    private val applicationContext =
        context.applicationContext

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
}