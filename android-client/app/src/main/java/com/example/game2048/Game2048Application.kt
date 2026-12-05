package com.example.game2048

import android.app.Application
import com.example.game2048.di.AppContainer

class Game2048Application : Application() {

    val container: AppContainer by lazy {
        AppContainer(this)
    }
}