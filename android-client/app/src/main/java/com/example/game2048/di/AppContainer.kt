package com.example.game2048.di

import android.content.Context
import com.example.game2048.data.local.GameDatabase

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
}